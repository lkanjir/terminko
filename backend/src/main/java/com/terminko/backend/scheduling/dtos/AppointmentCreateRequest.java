package com.terminko.backend.scheduling.dtos;

import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;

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
    @Size(max = 200) String idempotencyKey,
    @Email @Size(max = 320) String patientEmail
) {
    public AppointmentCreateRequest(Long doctorId, OffsetDateTime startsAt, Integer durationMinutes,
                                    String patientName, String patientPhone, String reason, Long callId,
                                    AppointmentSource source, AppointmentStatus status, String idempotencyKey) {
        this(doctorId, startsAt, durationMinutes, patientName, patientPhone, reason,
                callId, source, status, idempotencyKey, null);
    }
}
