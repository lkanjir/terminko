package com.terminko.backend.scheduling.dtos;

import com.terminko.backend.scheduling.entity.ScheduleRecurrenceType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

public record ScheduleRuleResponse(
        Long id,
        Long doctorId,
        Long groupId,
        String name,
        ScheduleRecurrenceType recurrenceType,
        LocalDate dtstartDate,
        LocalDate untilDate,
        String rrule,
        List<LocalDate> dates,
        LocalTime startTime,
        LocalTime endTime,
        boolean endsNextDay,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
