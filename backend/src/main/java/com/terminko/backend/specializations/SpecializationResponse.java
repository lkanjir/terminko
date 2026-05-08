package com.terminko.backend.specializations;

import java.time.LocalDateTime;

public record SpecializationResponse(
    Long id,
    String name,
    String description,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
}
