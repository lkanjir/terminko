package com.terminko.backend.scheduling.notifications;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "terminko.email.enabled", havingValue = "true")
public class AppointmentEmailReminderScheduler {
    private final JdbcTemplate jdbc;

    public AppointmentEmailReminderScheduler(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    @Scheduled(fixedDelayString = "${terminko.email.reminder-poll-delay-ms:60000}",
            initialDelayString = "${terminko.email.reminder-initial-delay-ms:5000}")
    public void runOnce() {
        // A pending reminder belongs to the exact appointment time, recipient and doctor.
        jdbc.update("""
                UPDATE terminko.appointment_email_outbox AS o
                SET status = 'CANCELLED', next_attempt_at = NULL, leased_until = NULL,
                    lease_token = NULL, last_error = NULL
                WHERE o.event_type = 'REMINDER'
                  AND o.status IN ('PENDING', 'RETRY', 'PROCESSING')
                  AND NOT EXISTS (
                      SELECT 1 FROM terminko.appointments AS a
                      WHERE a.id = o.appointment_id
                        AND a.status = 'CONFIRMED'
                        AND a.starts_at = o.starts_at
                        AND a.starts_at > now()
                        AND a.patient_email = o.recipient_email
                        AND a.doctor_id = o.doctor_id
                  )
                """);

        // The partial unique index makes repeated polls and concurrent instances safe.
        jdbc.update("""
                INSERT INTO terminko.appointment_email_outbox
                    (appointment_id, event_type, recipient_email, patient_name,
                     doctor_name, doctor_time_zone, starts_at, doctor_id)
                SELECT a.id, 'REMINDER', a.patient_email, a.patient_name,
                       d.full_name, d.time_zone, a.starts_at, d.id
                FROM terminko.appointments AS a
                JOIN terminko.doctors AS d ON d.id = a.doctor_id
                WHERE a.status = 'CONFIRMED'
                  AND a.patient_email IS NOT NULL
                  AND a.starts_at > now()
                  AND a.starts_at <= now() + interval '24 hours'
                ON CONFLICT DO NOTHING
                """);
    }
}
