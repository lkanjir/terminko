package com.terminko.backend.calls.dtos;

import com.terminko.backend.calls.entity.CallStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record CallStatusUpdateRequest(
        @NotNull CallStatus status,
        @NotNull OffsetDateTime endedAt,
        @Min(0) Integer durationSeconds,
        @Size(max = 10_000) String summary,
        @Size(max = 255) String outcome
) {
}
