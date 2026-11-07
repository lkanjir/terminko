package com.terminko.backend.shared.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.terminko.backend.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(PostgresTestConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class SignedJwtResourceServerIntegrationTest {
    private static final RSAKey SIGNING_KEY = signingKey();
    private static final RSAKey UNTRUSTED_KEY = signingKey();
    private static final HttpServer JWKS_SERVER = startJwksServer();
    private static final String ISSUER = "http://127.0.0.1:" + JWKS_SERVER.getAddress().getPort() + "/realms/terminko-test";

    @Autowired MockMvc mvc;

    @DynamicPropertySource
    static void securityProperties(DynamicPropertyRegistry registry) {
        registry.add("terminko.security.issuer-uri", () -> ISSUER);
        registry.add("terminko.security.audience", () -> "terminko-api");
    }

    @AfterAll
    static void stopJwksServer() {
        JWKS_SERVER.stop(0);
    }

    @Test
    void signedBearerTokensEnforceIssuerAudienceSignatureAndKeycloakRoles() throws Exception {
        var admin = sign(SIGNING_KEY, ISSUER, "terminko-api",
                Map.of("realm_access", Map.of("roles", List.of("admin"))));
        mvc.perform(get("/api/doctors/count").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());

        var agent = sign(SIGNING_KEY, ISSUER, "terminko-api",
                Map.of("resource_access", Map.of("terminko-api", Map.of("roles", List.of("agent")))));
        mvc.perform(get("/api/doctors/count").header("Authorization", "Bearer " + agent))
                .andExpect(status().isOk());
        mvc.perform(post("/api/doctors").header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());

        var wrongAudience = sign(SIGNING_KEY, ISSUER, "other-api",
                Map.of("realm_access", Map.of("roles", List.of("admin"))));
        mvc.perform(get("/api/doctors/count").header("Authorization", "Bearer " + wrongAudience))
                .andExpect(status().isUnauthorized());

        var wrongIssuer = sign(SIGNING_KEY, ISSUER + "-other", "terminko-api",
                Map.of("realm_access", Map.of("roles", List.of("admin"))));
        mvc.perform(get("/api/doctors/count").header("Authorization", "Bearer " + wrongIssuer))
                .andExpect(status().isUnauthorized());

        var wrongSignature = sign(UNTRUSTED_KEY, ISSUER, "terminko-api",
                Map.of("realm_access", Map.of("roles", List.of("admin"))));
        mvc.perform(get("/api/doctors/count").header("Authorization", "Bearer " + wrongSignature))
                .andExpect(status().isUnauthorized());
    }

    private static String sign(RSAKey key, String issuer, String audience, Map<String, Object> claims) throws JOSEException {
        var now = Instant.now();
        var builder = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .audience(audience)
                .subject("test-user")
                .issueTime(Date.from(now.minusSeconds(10)))
                .expirationTime(Date.from(now.plusSeconds(300)));
        claims.forEach(builder::claim);
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(),
                builder.build());
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    private static RSAKey signingKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("test-key").generate();
        } catch (JOSEException ex) {
            throw new IllegalStateException("Cannot generate test signing key", ex);
        }
    }

    private static HttpServer startJwksServer() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", SignedJwtResourceServerIntegrationTest::respond);
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot start test JWKS server", ex);
        }
    }

    private static void respond(HttpExchange exchange) throws IOException {
        var path = exchange.getRequestURI().getPath();
        String body;
        if (path.contains(".well-known")) {
            body = "{\"issuer\":\"" + ISSUER + "\",\"jwks_uri\":\""
                    + "http://127.0.0.1:" + JWKS_SERVER.getAddress().getPort() + "/jwks\"}";
        } else if (path.equals("/jwks")) {
            body = new JWKSet(SIGNING_KEY.toPublicJWK()).toString();
        } else {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }
        var bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        try (var stream = exchange.getResponseBody()) {
            stream.write(bytes);
        }
    }
}
