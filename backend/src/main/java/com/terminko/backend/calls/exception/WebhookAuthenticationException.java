package com.terminko.backend.calls.exception;

public class WebhookAuthenticationException extends RuntimeException {
    public WebhookAuthenticationException() {
        super("Invalid ElevenLabs webhook signature.");
    }
}
