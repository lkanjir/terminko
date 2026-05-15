package com.terminko.backend.scheduling.dtos;

import java.time.OffsetDateTime;

public record AvailabilityDoctorResponse(
        Long doctorId,
        String doctorName,
        Long specializationId,
        String specializationName,
        OffsetDateTime firstAvailableStartsAt,
        OffsetDateTime firstAvailableEndsAt,
        Integer durationMinutes
) {
}