package com.terminko.backend.calls;

import tools.jackson.databind.ObjectMapper;
import com.terminko.backend.calls.services.CallMessageService;
import com.terminko.backend.calls.services.CallService;
import com.terminko.backend.shared.exception.GlobalExceptionHandler;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CallWebhookControllerTest {
    private static final long NOW = 1_800_000_000L;
    private static final String BODY = """
            {"type":"post_call_transcription","data":{"conversation_id":"conv-1","transcript":[{"role":"user","message":"Hello"}]}}
            """;

    @Test
    void unsignedPayloadNeverReachesCallService() throws Exception {
        var messageService = mock(CallMessageService.class);
        var mvc = mockMvc(messageService);

        mvc.perform(post("/api/calls/messages").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        verify(messageService, never()).completeCallWithElevenLabsWebhook(any(), anyString());
    }

    @Test
    void signedPayloadReachesCallService() throws Exception {
        var messageService = mock(CallMessageService.class);
        var mvc = mockMvc(messageService);
        var body = BODY.getBytes(StandardCharsets.UTF_8);

        mvc.perform(post("/api/calls/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("ElevenLabs-Signature", ElevenLabsWebhookSignatureVerifierTest.sign(body, NOW))
                        .content(body))
                .andExpect(status().isOk());
        verify(messageService).completeCallWithElevenLabsWebhook(any(), anyString());
    }

    @Test
    void signedButInvalidPayloadIsRejectedBeforeCallService() throws Exception {
        var messageService = mock(CallMessageService.class);
        var mvc = mockMvc(messageService);
        var body = "{\"type\":\"post_call_transcription\",\"data\":{\"conversation_id\":\"\",\"transcript\":[]}}"
                .getBytes(StandardCharsets.UTF_8);

        mvc.perform(post("/api/calls/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("ElevenLabs-Signature", ElevenLabsWebhookSignatureVerifierTest.sign(body, NOW))
                        .content(body))
                .andExpect(status().isBadRequest());
        verify(messageService, never()).completeCallWithElevenLabsWebhook(any(), anyString());
    }

    private org.springframework.test.web.servlet.MockMvc mockMvc(CallMessageService messageService) {
        var verifier = new ElevenLabsWebhookSignatureVerifier("test-webhook-secret", Clock.fixed(Instant.ofEpochSecond(NOW), ZoneOffset.UTC));
        var validator = Validation.buildDefaultValidatorFactory().getValidator();
        var controller = new CallController(mock(CallService.class), messageService, verifier, new ObjectMapper(), validator);
        return MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build();
    }
}
