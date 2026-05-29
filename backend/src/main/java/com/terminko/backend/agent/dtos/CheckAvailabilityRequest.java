package com.terminko.backend.agent.dtos;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CheckAvailabilityRequest(
        String specialization,
        String doctorName,
        LocalDate date,
        LocalDateTime preferredTime
) {
}
