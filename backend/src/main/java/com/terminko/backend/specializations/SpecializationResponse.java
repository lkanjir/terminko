package com.terminko.backend.specializations;

import java.time.OffsetDateTime;

public record SpecializationResponse(
    Long id,
    String name,
    String description,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
