package com.terminko.backend.calls.dtos;

import com.terminko.backend.calls.entity.CallMessageSpeaker;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record CallMessageCreateRequest(
        @NotNull CallMessageSpeaker speaker,
        @NotBlank @Size(max = 10_000) String textContent,
        OffsetDateTime occurredAt
) {
}
