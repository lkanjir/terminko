package com.terminko.backend.doctors;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record DoctorCreateRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotEmpty List<@Positive Long> specializationIds,
        @NotBlank @Size(max = 500) String address,
        @Email @Size(max = 320) String email,
        @Size(max = 50) String phoneNumber,
        @NotNull @Positive Integer defaultAppointmentMinutes,
        @NotBlank @Size(max = 100) String timeZone
) {
}
