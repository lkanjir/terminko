package com.terminko.backend.doctors;

import com.terminko.backend.specializations.Specialization;

import java.time.LocalDateTime;

public record DoctorResponse(Long id, String fullName, boolean isActive, LocalDateTime createdAt, LocalDateTime updatedAt,
                             Specialization specialization, String address) {

}
