package com.terminko.backend.shared;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtAudienceValidatorTest {
    @Test
    void acceptsTokenWithConfiguredAudience() {
        var validator = new JwtAudienceValidator(List.of("terminko-api-dev"));

        var result = validator.validate(jwtWithAudience("account", "terminko-api-dev"));

        assertThat(result.hasErrors()).isFalse();
    }

    @Test
    void rejectsTokenWithoutConfiguredAudience() {
        var validator = new JwtAudienceValidator(List.of("terminko-api-dev"));

        var result = validator.validate(jwtWithAudience("account"));

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void requiresAtLeastOneAudience() {
        assertThatThrownBy(() -> new JwtAudienceValidator(List.of(" ")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("At least one accepted audience must be configured");
    }

    private static Jwt jwtWithAudience(String... audience) {
        return new Jwt(
                "token",
                Instant.now(),
                Instant.now().plusSeconds(60),
                Map.of("alg", "none"),
                Map.of("aud", List.of(audience))
        );
    }
}
