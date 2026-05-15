package com.terminko.backend.scheduling.dtos;

import java.time.OffsetDateTime;

public record ScheduleRuleGroupResponse(
    Long id,
    Long doctorId,
    String name,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
