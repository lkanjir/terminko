package com.terminko.backend.doctors;

import com.terminko.backend.specializations.SpecializationResponse;

import java.time.LocalDateTime;
import java.util.List;


public record DoctorResponse(
        Long id,
        String fullName,
        boolean isActive,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        SpecializationResponse specialization,
        List<SpecializationResponse> specializations,
        String address,
        String email,
        String phoneNumber,
        Integer defaultAppointmentMinutes,
        String timeZone
) {
}
