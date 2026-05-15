package com.terminko.backend.scheduling.dtos;

import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record TimeWindowRequest(
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        boolean endsNextDay
) {
}
