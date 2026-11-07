package com.terminko.backend.scheduling.notifications;

import java.time.OffsetDateTime;

public record AppointmentEmailEvent(
        Type type,
        String patientEmail,
        String patientName,
        String doctorName,
        OffsetDateTime startsAt,
        String doctorTimeZone,
        Long appointmentId,
        Long doctorId
) {
    public enum Type { CONFIRMED, CANCELLED, RESCHEDULED, REMINDER }

    public AppointmentEmailEvent(Type type, String patientEmail, String patientName, String doctorName,
                                 OffsetDateTime startsAt, String doctorTimeZone) {
        this(type, patientEmail, patientName, doctorName, startsAt, doctorTimeZone, null, null);
    }
}
