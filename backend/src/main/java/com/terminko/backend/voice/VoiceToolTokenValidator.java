package com.terminko.backend.voice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class VoiceToolTokenValidator {
    private static final String BEARER_PREFIX = "Bearer ";
    private final String expectedToken;

    public VoiceToolTokenValidator(@Value("${TOOL_TOKEN:}") String expectedToken) {
        this.expectedToken = expectedToken == null ? "" : expectedToken.trim();
    }

    public void requireAuthorized(String authorizationHeader, String toolTokenHeader) {
        if (expectedToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Voice tool token is not configured");
        }

        var candidate = tokenFromAuthorizationHeader(authorizationHeader);
        if (candidate == null || candidate.isBlank()) {
            candidate = toolTokenHeader;
        }

        if (!matches(candidate)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid voice tool token");
        }
    }

    boolean matches(String candidate) {
        if (candidate == null || candidate.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                candidate.trim().getBytes(StandardCharsets.UTF_8)
        );
    }

    private String tokenFromAuthorizationHeader(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            return null;
        }

        return authorizationHeader.substring(BEARER_PREFIX.length());
    }
}
