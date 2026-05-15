package com.terminko.backend.scheduling.dtos;

import java.time.LocalTime;

public record TimeWindowResponse(
        LocalTime startTime,
        LocalTime endTime,
        boolean endsNextDay
) {
}
