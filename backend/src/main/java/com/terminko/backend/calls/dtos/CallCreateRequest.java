package com.terminko.backend.calls.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CallCreateRequest(
        @NotBlank @Size(max = 255)
        String elevenLabsConversationId,
        @Pattern(
                regexp = "^\\+[1-9]\\d{1,14}$",
                message = "callerPhone must be a valid E.164 phone number."
        )
        String callerPhone
) {
}
