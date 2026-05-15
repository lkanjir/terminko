package com.terminko.backend.scheduling.dtos;

import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record AppointmentCreateRequest(
    @NotNull @Positive Long doctorId,
    @NotNull OffsetDateTime startsAt,
    @Positive Integer durationMinutes,
    @Size(max = 200) String patientName,
    @Size(max = 100) String patientPhone,
    @Size(max = 1000) String reason,
    @Positive Long callId,
    AppointmentSource source,
    AppointmentStatus status,
    @Size(max = 200) String idempotencyKey
) {
}
