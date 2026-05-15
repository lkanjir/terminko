package com.terminko.backend.scheduling.dtos;

import java.time.OffsetDateTime;

public record AvailabilitySlotResponse(
        Long doctorId,
        String doctorName,
        Long specializationId,
        String specializationName,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        Integer durationMinutes
) {
}