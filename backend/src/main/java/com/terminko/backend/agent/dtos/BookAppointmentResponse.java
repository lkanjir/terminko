package com.terminko.backend.agent.dtos;

public record BookAppointmentResponse(boolean success,Long appointmentId, String message) {
}
