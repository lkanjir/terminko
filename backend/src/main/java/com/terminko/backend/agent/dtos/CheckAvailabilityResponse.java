package com.terminko.backend.agent.dtos;

import java.util.List;

public record CheckAvailabilityResponse(List<AvailabilitySlot> slots, String message) {
}
