package com.terminko.backend.doctors;

import com.terminko.backend.specializations.Specialization;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DoctorCreateRequest(
        @NotBlank @Size(max = 100) String fullName,
        Specialization specialization,
        @NotBlank @Size(max = 500) String address
) {
}
