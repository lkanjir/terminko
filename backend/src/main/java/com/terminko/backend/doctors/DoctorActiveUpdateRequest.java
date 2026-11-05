package com.terminko.backend.doctors;

import jakarta.validation.constraints.NotNull;

public record DoctorActiveUpdateRequest(@NotNull Boolean active) {
}
