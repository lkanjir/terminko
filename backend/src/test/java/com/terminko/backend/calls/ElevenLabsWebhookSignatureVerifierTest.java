package com.terminko.backend.calls;

import com.terminko.backend.calls.exception.WebhookAuthenticationException;
import com.terminko.backend.calls.exception.WebhookConfigurationException;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ElevenLabsWebhookSignatureVerifierTest {
    private static final String SECRET = "test-webhook-secret";
    private static final long NOW = 1_800_000_000L;
    private static final Clock CLOCK = Clock.fixed(Instant.ofEpochSecond(NOW), ZoneOffset.UTC);
    private final ElevenLabsWebhookSignatureVerifier verifier = new ElevenLabsWebhookSignatureVerifier(SECRET, CLOCK);

    @Test
    void acceptsSignatureOfExactRawBodyIncludingUnicode() {
        var body = "{\"message\":\"čaj ☕\"}".getBytes(StandardCharsets.UTF_8);
        assertDoesNotThrow(() -> verifier.verify(body, sign(body, NOW)));
        assertEquals(verifier.verify(body, sign(body, NOW)), verifier.verify(body, sign(body, NOW - 60)));
    }

    @Test
    void rejectsMissingMalformedAndDuplicateSignatureParts() {
        var body = "{}".getBytes(StandardCharsets.UTF_8);
        assertThrows(WebhookAuthenticationException.class, () -> verifier.verify(body, null));
        assertThrows(WebhookAuthenticationException.class, () -> verifier.verify(body, "t=abc,v0=bad"));
        assertThrows(WebhookAuthenticationException.class, () -> verifier.verify(body, sign(body, NOW) + ",t=" + NOW));
    }

    @Test
    void rejectsTamperedBodyAndExpiredOrFutureTimestamp() {
        var body = "{}".getBytes(StandardCharsets.UTF_8);
        assertThrows(WebhookAuthenticationException.class, () -> verifier.verify("{ }".getBytes(StandardCharsets.UTF_8), sign(body, NOW)));
        assertThrows(WebhookAuthenticationException.class, () -> verifier.verify(body, sign(body, NOW - 1801)));
        assertThrows(WebhookAuthenticationException.class, () -> verifier.verify(body, sign(body, NOW + 1801)));
    }

    @Test
    void missingSecretFailsClosed() {
        var unconfigured = new ElevenLabsWebhookSignatureVerifier("", CLOCK);
        assertThrows(WebhookConfigurationException.class, () -> unconfigured.verify("{}".getBytes(StandardCharsets.UTF_8), sign("{}".getBytes(StandardCharsets.UTF_8), NOW)));
    }

    static String sign(byte[] body, long timestamp) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update(Long.toString(timestamp).getBytes(StandardCharsets.UTF_8));
            mac.update((byte) '.');
            return "t=" + timestamp + ",v0=" + HexFormat.of().formatHex(mac.doFinal(body));
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }
}
