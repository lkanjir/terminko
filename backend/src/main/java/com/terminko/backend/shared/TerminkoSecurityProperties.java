package com.terminko.backend.shared;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "terminko.security")
public class TerminkoSecurityProperties {
    private List<String> requiredAudiences = List.of("terminko-api-dev");

    private Cors cors = new Cors();

    public List<String> getRequiredAudiences() {
        return requiredAudiences;
    }

    public void setRequiredAudiences(List<String> requiredAudiences) {
        this.requiredAudiences = clean(requiredAudiences);
    }

    public Cors getCors() {
        return cors;
    }

    public void setCors(Cors cors) {
        this.cors = cors == null ? new Cors() : cors;
    }

    private static List<String> clean(List<String> values) {
        if (values == null) {
            return List.of();
        }

        var cleaned = new ArrayList<String>();

        for (String value : values) {
            if (value == null) {
                continue;
            }

            for (String part : value.split(",")) {
                var trimmed = part.trim();

                if (!trimmed.isEmpty()) {
                    cleaned.add(trimmed);
                }
            }
        }

        return List.copyOf(cleaned);
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173", "http://127.0.0.1:5173");

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = clean(allowedOrigins);
        }
    }
}
