package com.terminko.backend.calls.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;

public record CallTranscriptCompleteRequest(
        @NotBlank @Size(max = 255) String elevenLabsConversationId,
        @NotNull OffsetDateTime endedAt,
        @NotNull @Positive Integer durationSeconds,
        @NotBlank String summary,
        @NotBlank String outcome,
        @NotEmpty @Size(max = 1_000) List<@Valid TranscriptMessageRequest> transcript
) {
}
