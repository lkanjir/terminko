package com.terminko.backend.scheduling.dtos;

import com.terminko.backend.scheduling.entity.ScheduleRecurrenceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ScheduleRuleRequest(
        @NotBlank @Size(max = 200) String name,
        Long groupId,
        @NotNull ScheduleRecurrenceType recurrenceType,
        @NotNull LocalDate dtstartDate,
        LocalDate untilDate,
        @Size(max = 1000) String rrule,
        List<LocalDate> dates,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        boolean endsNextDay
) {
}
