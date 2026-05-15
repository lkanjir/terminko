package com.terminko.backend.doctors;

import com.terminko.backend.specializations.SpecializationResponse;

import java.time.LocalDateTime;


public record DoctorResponse(
        Long id,
        String fullName,
        boolean isActive,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        SpecializationResponse specialization,
        String address,
        Integer defaultAppointmentMinutes,
        String timeZone
) {
}