package com.terminko.backend.shared;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

final class JwtAudienceValidator implements OAuth2TokenValidator<Jwt> {
    private static final OAuth2Error INVALID_AUDIENCE = new OAuth2Error(
            "invalid_token",
            "The token audience is not accepted by this API",
            null
    );

    private final Set<String> acceptedAudiences;

    JwtAudienceValidator(Collection<String> acceptedAudiences) {
        this.acceptedAudiences = acceptedAudiences.stream()
                .map(String::trim)
                .filter(audience -> !audience.isEmpty())
                .collect(Collectors.toUnmodifiableSet());

        if (this.acceptedAudiences.isEmpty()) {
            throw new IllegalArgumentException("At least one accepted audience must be configured");
        }
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        var hasAcceptedAudience = token.getAudience().stream().anyMatch(acceptedAudiences::contains);

        if (hasAcceptedAudience) {
            return OAuth2TokenValidatorResult.success();
        }

        return OAuth2TokenValidatorResult.failure(INVALID_AUDIENCE);
    }
}
