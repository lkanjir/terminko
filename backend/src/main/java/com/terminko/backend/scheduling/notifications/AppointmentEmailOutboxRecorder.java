package com.terminko.backend.scheduling.notifications;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@ConditionalOnProperty(name = "terminko.email.enabled", havingValue = "true")
public class AppointmentEmailOutboxRecorder {
    private final JdbcTemplate jdbc;

    public AppointmentEmailOutboxRecorder(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void record(AppointmentEmailEvent event) {
        jdbc.update("""
                INSERT INTO terminko.appointment_email_outbox
                    (appointment_id, event_type, recipient_email, patient_name,
                     doctor_name, doctor_time_zone, starts_at, doctor_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                event.appointmentId(), event.type().name(), event.patientEmail(), event.patientName(),
                event.doctorName(), event.doctorTimeZone(), event.startsAt(), event.doctorId());
    }
}
