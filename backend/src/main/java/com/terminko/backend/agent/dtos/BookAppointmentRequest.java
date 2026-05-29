package com.terminko.backend.agent.dtos;

public record BookAppointmentRequest(Long slotId, String patientName, String patientPhone, Long patientId) {
}
