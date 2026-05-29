package com.terminko.backend.elevenlabs;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "elevenlabs")
public record ElevenLabsProperties(String apiKey,String agentId,String baseUrl) {
}
