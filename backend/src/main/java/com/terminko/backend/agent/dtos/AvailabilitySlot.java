package com.terminko.backend.agent.dtos;

import java.time.LocalDateTime;

public record AvailabilitySlot(Long slotId, String doctorName, String specialization, LocalDateTime startTime) {}

