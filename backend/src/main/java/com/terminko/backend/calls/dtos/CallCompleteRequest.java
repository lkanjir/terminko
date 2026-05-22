package com.terminko.backend.calls.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.OffsetDateTime;

public record CallCompleteRequest(
        @NotNull OffsetDateTime endedAt,
        @NotNull @Positive Integer durationSeconds,
        @NotBlank String summary,
        @NotBlank String outcome
) {
}
