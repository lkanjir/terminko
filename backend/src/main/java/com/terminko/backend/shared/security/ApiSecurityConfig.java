package com.terminko.backend.shared.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.SupplierJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Configuration
public class ApiSecurityConfig {
    private final String issuerUri;
    private final String audience;

    public ApiSecurityConfig(
            @Value("${terminko.security.issuer-uri:}") String issuerUri,
            @Value("${terminko.security.audience:}") String audience
    ) {
        this.issuerUri = issuerUri;
        this.audience = audience;
    }

    @Bean
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/health/**", "/error", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        // The ElevenLabs endpoint is authenticated by its webhook signature, not a Keycloak JWT.
                        .requestMatchers(HttpMethod.POST, "/api/calls/messages").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/calls", "/api/calls/*/messages", "/api/appointments")
                        .hasAnyRole("ADMIN", "AGENT")
                        .requestMatchers(HttpMethod.PATCH, "/api/appointments/*/status", "/api/calls/*/status")
                        .hasAnyRole("ADMIN", "AGENT")
                        .requestMatchers(HttpMethod.GET, "/api/appointments/*/email-notifications")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("ADMIN", "AGENT")
                        .requestMatchers("/api/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder() {
        // Lazy initialization keeps health checks available if Keycloak is temporarily unavailable.
        // Missing security settings still fail closed for every bearer token.
        if (!StringUtils.hasText(issuerUri) || !StringUtils.hasText(audience)) {
            return token -> { throw new BadJwtException("Keycloak issuer and audience must be configured"); };
        }
        return new SupplierJwtDecoder(() -> {
            var decoder = NimbusJwtDecoder.withIssuerLocation(issuerUri).build();
            OAuth2TokenValidator<Jwt> audienceValidator = jwt -> jwt.getAudience().contains(audience)
                    ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error(
                            "invalid_token", "JWT audience does not include the Terminko API", null));
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                    JwtValidators.createDefaultWithIssuer(issuerUri), audienceValidator));
            return decoder;
        });
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::authorities);
        return converter;
    }

    Collection<GrantedAuthority> authorities(Jwt jwt) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        addRoles(authorities, jwt.getClaimAsMap("realm_access"));
        Map<String, Object> resources = jwt.getClaimAsMap("resource_access");
        if (resources != null && StringUtils.hasText(audience)) {
            var client = resources.get(audience);
            if (client instanceof Map<?, ?> clientAccess) {
                addRoles(authorities, clientAccess);
            }
        }
        return authorities;
    }

    private void addRoles(Set<GrantedAuthority> authorities, Map<?, ?> access) {
        if (access == null || !(access.get("roles") instanceof Collection<?> roles)) return;
        for (var role : roles) {
            if (role instanceof String name && (name.equalsIgnoreCase("admin") || name.equalsIgnoreCase("agent"))) {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + name.toUpperCase()));
            }
        }
    }
}
