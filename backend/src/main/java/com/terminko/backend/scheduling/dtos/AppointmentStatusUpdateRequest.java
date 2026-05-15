package com.terminko.backend.scheduling.dtos;

import com.terminko.backend.scheduling.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;

public record AppointmentStatusUpdateRequest(
    @NotNull AppointmentStatus status
) {
}
