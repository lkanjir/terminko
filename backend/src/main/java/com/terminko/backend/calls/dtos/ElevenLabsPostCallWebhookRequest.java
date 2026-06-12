package com.terminko.backend.calls.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record ElevenLabsPostCallWebhookRequest(
        @NotBlank String type,
        @NotNull @Valid Data data
) {
    public record Data(
            @JsonProperty("conversation_id")
            @NotBlank @Size(max = 255) String conversationId,
            @NotEmpty @Size(max = 1_000) List<@Valid TranscriptTurn> transcript,
            Metadata metadata,
            Analysis analysis
    ) {
    }

    public record TranscriptTurn(
            @NotBlank String role,
            @NotBlank @Size(max = 10_000) String message,
            @JsonProperty("time_in_call_secs")
            Integer timeInCallSecs,
            @JsonProperty("tool_calls")
            List<Map<String, Object>> toolCalls,
            @JsonProperty("tool_results")
            List<Map<String, Object>> toolResults
    ) {
    }

    public record Metadata(
            @JsonProperty("call_duration_secs")
            Integer callDurationSecs
    ) {
    }

    public record Analysis(
            @JsonProperty("transcript_summary")
            String transcriptSummary,
            @JsonProperty("call_successful")
            String callSuccessful
    ) {
    }
}
