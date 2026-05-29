package com.terminko.backend.voice;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VoiceToolTokenValidatorTest {
    @Test
    void acceptsBearerToken() {
        var validator = new VoiceToolTokenValidator("secret-token");

        validator.requireAuthorized("Bearer secret-token", null);
    }

    @Test
    void acceptsToolTokenHeader() {
        var validator = new VoiceToolTokenValidator("secret-token");

        validator.requireAuthorized(null, "secret-token");
    }

    @Test
    void rejectsInvalidToken() {
        var validator = new VoiceToolTokenValidator("secret-token");

        assertThatThrownBy(() -> validator.requireAuthorized("Bearer wrong-token", null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(401));
    }

    @Test
    void rejectsWhenExpectedTokenIsNotConfigured() {
        var validator = new VoiceToolTokenValidator("");

        assertThatThrownBy(() -> validator.requireAuthorized("Bearer secret-token", null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(401));
    }
}
