package com.terminko.backend.calls.exception;

public class WebhookConfigurationException extends RuntimeException {
    public WebhookConfigurationException() {
        super("ElevenLabs webhook verification is not configured.");
    }
}
