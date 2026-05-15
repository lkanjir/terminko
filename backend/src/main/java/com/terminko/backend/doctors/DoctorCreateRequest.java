package com.terminko.backend.doctors;

import com.terminko.backend.specializations.Specialization;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record DoctorCreateRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotNull @Positive Long specializationId,
        @NotBlank @Size(max = 500) String address,
        @NotNull @Positive Integer defaultAppointmentMinutes,
        @NotBlank @Size(max = 100) String timeZone
) {
}
