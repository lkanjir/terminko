package com.terminko.backend.scheduling.dtos;

import com.terminko.backend.scheduling.entity.ScheduleOverrideMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record ScheduleOverrideRangeRequest(
        @NotNull LocalDate fromDate,
        @NotNull LocalDate toDate,
        @NotNull ScheduleOverrideMode mode,
        @Size(max = 500) String reason,
        @Valid List<TimeWindowRequest> windows
) {
}
