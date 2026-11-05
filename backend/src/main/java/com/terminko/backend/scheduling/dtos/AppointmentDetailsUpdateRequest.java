package com.terminko.backend.scheduling.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Full replacement of patient-facing appointment details. All four JSON keys must be present;
 * null or blank values clear the corresponding field.
 */
public record AppointmentDetailsUpdateRequest(
        @JsonProperty(value = "patientName", required = true)
        @Size(max = 200) String patientName,
        @JsonProperty(value = "patientPhone", required = true)
        @Size(max = 100) String patientPhone,
        @JsonProperty(value = "patientEmail", required = true)
        @Email @Size(max = 320) String patientEmail,
        @JsonProperty(value = "reason", required = true)
        @Size(max = 1000) String reason
) {
}
