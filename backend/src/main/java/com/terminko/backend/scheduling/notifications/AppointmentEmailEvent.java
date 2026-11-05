package com.terminko.backend.scheduling.notifications;

import java.time.OffsetDateTime;

public record AppointmentEmailEvent(
        Type type,
        String patientEmail,
        String patientName,
        String doctorName,
        OffsetDateTime startsAt,
        String doctorTimeZone
) {
    public enum Type { CONFIRMED, CANCELLED, RESCHEDULED }
}
