package com.terminko.backend.shared.security;

import com.terminko.backend.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(PostgresTestConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class ApiSecurityConfigTests {
    @Autowired MockMvc mvc;
    @Autowired ApiSecurityConfig securityConfig;

    @Test
    void healthIsPublicButPatientAndAdministrativeDataRequireAuthentication() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
        mvc.perform(get("/api/appointments")
                        .param("from", "2026-11-05T08:00:00Z")
                        .param("to", "2026-11-06T08:00:00Z"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"elevenLabsConversationId\":\"unauthorized\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void agentCanReadAndCreateCallsButCannotManageDoctors() throws Exception {
        var agent = jwt().authorities(new SimpleGrantedAuthority("ROLE_AGENT"));
        mvc.perform(get("/api/doctors/count").with(agent)).andExpect(status().isOk());
        mvc.perform(post("/api/doctors").with(agent)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/calls").with(agent)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCanReachAdministrativeMutations() throws Exception {
        mvc.perform(post("/api/doctors")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyAdminCanReadAppointmentEmailDeliveryStatus() throws Exception {
        mvc.perform(get("/api/appointments/999999999/email-notifications")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AGENT"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/appointments/999999999/email-notifications")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void agentCanReportCallOutcomeButTokenWithoutRoleCannot() throws Exception {
        mvc.perform(patch("/api/calls/1/status")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AGENT")))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotIn(401, 403));
        mvc.perform(patch("/api/calls/1/status")
                        .with(jwt().authorities())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyRealmOrConfiguredClientRolesGrantAccess() {
        var config = new ApiSecurityConfig("https://id.example/realms/terminko", "terminko-api");
        var token = Jwt.withTokenValue("test")
                .header("alg", "none")
                .claim("sub", "123")
                .claim("realm_access", Map.of("roles", List.of("admin")))
                .claim("resource_access", Map.of(
                        "terminko-api", Map.of("roles", List.of("agent")),
                        "other-app", Map.of("roles", List.of("admin"))))
                .build();
        assertThat(config.authorities(token))
                .containsExactlyInAnyOrder(
                        new SimpleGrantedAuthority("ROLE_ADMIN"),
                        new SimpleGrantedAuthority("ROLE_AGENT"));

        var otherClientOnly = Jwt.withTokenValue("test")
                .header("alg", "none")
                .claim("sub", "123")
                .claim("resource_access", Map.of("other-app", Map.of("roles", List.of("admin"))))
                .build();
        assertThat(config.authorities(otherClientOnly)).isEmpty();
    }

    @Test
    void missingIssuerOrAudienceCannotAuthenticateBearerToken() {
        var config = new ApiSecurityConfig("", "");
        assertThatThrownBy(() -> config.jwtDecoder().decode("any-token"))
                .isInstanceOf(BadJwtException.class);
    }
}
