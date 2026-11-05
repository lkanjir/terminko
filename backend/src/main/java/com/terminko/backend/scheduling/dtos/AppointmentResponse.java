package com.terminko.backend.scheduling.dtos;

import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record AppointmentResponse(
    Long id,
    Long doctorId,
    String doctorName,
    Long callId,
    String patientName,
    String patientPhone,
    String reason,
    AppointmentSource source,
    AppointmentStatus status,
    OffsetDateTime startsAt,
    OffsetDateTime endsAt,
    LocalDate localDate,
    String idempotencyKey,
    OffsetDateTime cancelledAt,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt,
    String patientEmail
) {
}
