package com.terminko.backend.calls;

import com.terminko.backend.calls.exception.WebhookAuthenticationException;
import com.terminko.backend.calls.exception.WebhookConfigurationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.HexFormat;

@Component
public class ElevenLabsWebhookSignatureVerifier {
    private static final long MAX_AGE_SECONDS = 30 * 60;
    private final String secret;
    private final Clock clock;

    @Autowired
    public ElevenLabsWebhookSignatureVerifier(@Value("${terminko.elevenlabs.webhook-secret:}") String secret) {
        this(secret, Clock.systemUTC());
    }

    ElevenLabsWebhookSignatureVerifier(String secret, Clock clock) {
        this.secret = secret;
        this.clock = clock;
    }

    public String verify(byte[] rawBody, String signatureHeader) {
        if (secret == null || secret.isBlank()) {
            throw new WebhookConfigurationException();
        }
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new WebhookAuthenticationException();
        }

        String timestamp = null;
        String signature = null;
        for (String part : signatureHeader.split(",", -1)) {
            String trimmed = part.trim();
            if (trimmed.startsWith("t=")) {
                if (timestamp != null) throw new WebhookAuthenticationException();
                timestamp = trimmed.substring(2);
            } else if (trimmed.startsWith("v0=")) {
                if (signature != null) throw new WebhookAuthenticationException();
                signature = trimmed.substring(3);
            }
        }
        if (timestamp == null || signature == null || !timestamp.matches("[0-9]+") || !signature.matches("[0-9a-fA-F]{64}")) {
            throw new WebhookAuthenticationException();
        }

        final long requestTime;
        try {
            requestTime = Instant.ofEpochSecond(Long.parseLong(timestamp)).getEpochSecond();
        } catch (NumberFormatException | DateTimeException ex) {
            throw new WebhookAuthenticationException();
        }
        long now = clock.instant().getEpochSecond();
        if (requestTime < now - MAX_AGE_SECONDS || requestTime > now + MAX_AGE_SECONDS) {
            throw new WebhookAuthenticationException();
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update(timestamp.getBytes(StandardCharsets.UTF_8));
            mac.update((byte) '.');
            byte[] expected = mac.doFinal(rawBody);
            if (!MessageDigest.isEqual(expected, HexFormat.of().parseHex(signature))) {
                throw new WebhookAuthenticationException();
            }
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(rawBody));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable", ex);
        }
    }
}
