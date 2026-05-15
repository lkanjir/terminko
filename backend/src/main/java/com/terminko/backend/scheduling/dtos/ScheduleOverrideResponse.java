package com.terminko.backend.scheduling.dtos;

import com.terminko.backend.scheduling.entity.ScheduleOverrideMode;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record ScheduleOverrideResponse(
        Long id,
        Long doctorId,
        LocalDate localDate,
        ScheduleOverrideMode mode,
        String reason,
        List<TimeWindowResponse> windows,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
