package com.terminko.backend.scheduling.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.OffsetDateTime;

public record AppointmentRescheduleRequest(
        @NotNull @Positive Long doctorId,
        @NotNull OffsetDateTime startsAt,
        @Positive Integer durationMinutes
) {
}
