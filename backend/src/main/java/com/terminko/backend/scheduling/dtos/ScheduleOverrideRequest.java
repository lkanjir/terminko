package com.terminko.backend.scheduling.dtos;

import com.terminko.backend.scheduling.entity.ScheduleOverrideMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ScheduleOverrideRequest(
        @NotNull ScheduleOverrideMode mode,
        @Size(max = 500) String reason,
        @Valid List<TimeWindowRequest> windows
) {
}
