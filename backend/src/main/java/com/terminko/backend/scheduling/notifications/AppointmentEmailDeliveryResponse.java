package com.terminko.backend.scheduling.notifications;

import java.time.OffsetDateTime;

public record AppointmentEmailDeliveryResponse(
        Long id,
        AppointmentEmailEvent.Type type,
        String recipientEmail,
        String status,
        int attemptCount,
        OffsetDateTime nextAttemptAt,
        OffsetDateTime sentAt,
        String lastError,
        OffsetDateTime createdAt
) {}
