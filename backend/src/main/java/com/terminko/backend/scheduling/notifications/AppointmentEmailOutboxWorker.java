package com.terminko.backend.scheduling.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "terminko.email.enabled", havingValue = "true")
public class AppointmentEmailOutboxWorker {
    private static final Logger log = LoggerFactory.getLogger(AppointmentEmailOutboxWorker.class);
    private static final int BATCH_SIZE = 20;
    private static final int MAX_ATTEMPTS = 8;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;
    private final AppointmentEmailSender sender;

    public AppointmentEmailOutboxWorker(JdbcTemplate jdbc, PlatformTransactionManager transactionManager,
                                        AppointmentEmailSender sender) {
        this.jdbc = jdbc;
        this.transactions = new TransactionTemplate(transactionManager);
        this.sender = sender;
    }

    @Scheduled(fixedDelayString = "${terminko.email.poll-delay-ms:30000}",
            initialDelayString = "${terminko.email.initial-delay-ms:30000}")
    public void runOnce() {
        var token = UUID.randomUUID();
        List<ClaimedEmail> claimed = transactions.execute(status -> claimDue(token));
        if (claimed == null) return;
        for (var email : claimed) {
            try {
                sendIfCurrent(email, token);
            } catch (Exception ex) {
                recordFailure(email, token, ex);
            }
        }
    }

    private void sendIfCurrent(ClaimedEmail email, UUID token) {
        // Appointment changes use the same row lock. A retry can therefore never send an
        // old confirmation or time after a newer cancellation or reschedule commits.
        transactions.executeWithoutResult(status -> {
            var current = email.event().type() == AppointmentEmailEvent.Type.CANCELLED
                    ? jdbc.queryForList("""
                    SELECT a.id FROM terminko.appointments AS a
                    WHERE a.id = ? AND a.status = 'CANCELLED'
                    FOR UPDATE OF a
                    """, Long.class, email.appointmentId())
                    : jdbc.queryForList("""
                    SELECT a.id FROM terminko.appointments AS a
                    WHERE a.id = ? AND a.status = 'CONFIRMED'
                      AND a.starts_at = ? AND a.starts_at > now()
                      AND a.patient_email = ?
                      AND a.doctor_id = ?
                    FOR UPDATE OF a
                    """, Long.class, email.appointmentId(), email.event().startsAt(),
                    email.event().patientEmail(), email.doctorId());
            // The batch claim may have expired while earlier emails were sent. Lock the
            // outbox row only after the appointment row to preserve the lock order.
            // A second worker can then neither reclaim nor send this row during SMTP.
            if (!ownsUnexpiredClaim(email.id(), token)) return;
            if (current.isEmpty()) {
                jdbc.update("""
                        UPDATE terminko.appointment_email_outbox
                        SET status = 'CANCELLED', next_attempt_at = NULL,
                            leased_until = NULL, lease_token = NULL, last_error = NULL
                        WHERE id = ? AND status = 'PROCESSING' AND lease_token = ?
                        """, email.id(), token);
                return;
            }
            sender.send(email.event());
            markSent(email.id(), token);
        });
    }

    private boolean ownsUnexpiredClaim(long id, UUID token) {
        return !jdbc.queryForList("""
                SELECT id FROM terminko.appointment_email_outbox
                WHERE id = ? AND status = 'PROCESSING' AND lease_token = ?
                  AND leased_until > clock_timestamp()
                FOR UPDATE
                """, Long.class, id, token).isEmpty();
    }

    private void markSent(long id, UUID token) {
        int updated = jdbc.update("""
                UPDATE terminko.appointment_email_outbox
                SET status = 'SENT', sent_at = now(), next_attempt_at = NULL, leased_until = NULL,
                    lease_token = NULL, last_error = NULL
                WHERE id = ? AND status = 'PROCESSING' AND lease_token = ?
                """, id, token);
        if (updated != 1) log.warn("Email outbox claim expired before completion for id {}", id);
    }

    private List<ClaimedEmail> claimDue(UUID token) {
        jdbc.update("""
                UPDATE terminko.appointment_email_outbox
                SET status = 'FAILED', next_attempt_at = NULL, leased_until = NULL,
                    lease_token = NULL,
                    last_error = 'Worker lease expired after final attempt; delivery outcome unknown'
                WHERE status = 'PROCESSING' AND leased_until <= now() AND attempt_count >= ?
                """, MAX_ATTEMPTS);
        return jdbc.query("""
                WITH due AS (
                    SELECT id FROM terminko.appointment_email_outbox
                    WHERE ((status IN ('PENDING', 'RETRY') AND next_attempt_at <= now())
                       OR (status = 'PROCESSING' AND leased_until <= now()))
                      AND attempt_count < ?
                    ORDER BY id
                    FOR UPDATE SKIP LOCKED
                    LIMIT ?
                )
                UPDATE terminko.appointment_email_outbox AS o
                SET status = 'PROCESSING', attempt_count = o.attempt_count + 1,
                    lease_token = ?, leased_until = now() + interval '2 minutes'
                FROM due WHERE o.id = due.id
                RETURNING o.id, o.appointment_id, o.doctor_id, o.event_type,
                          o.recipient_email, o.patient_name, o.doctor_name,
                          o.doctor_time_zone, o.starts_at, o.attempt_count
                """, ps -> {
                    ps.setInt(1, MAX_ATTEMPTS);
                    ps.setInt(2, BATCH_SIZE);
                    ps.setObject(3, token);
                }, (rs, rowNum) -> new ClaimedEmail(
                        rs.getLong("id"),
                        rs.getInt("attempt_count"),
                        rs.getObject("appointment_id", Long.class),
                        rs.getObject("doctor_id", Long.class),
                        new AppointmentEmailEvent(
                                AppointmentEmailEvent.Type.valueOf(rs.getString("event_type")),
                                rs.getString("recipient_email"),
                                rs.getString("patient_name"),
                                rs.getString("doctor_name"),
                                rs.getObject("starts_at", OffsetDateTime.class),
                                rs.getString("doctor_time_zone"),
                                rs.getObject("appointment_id", Long.class),
                                rs.getObject("doctor_id", Long.class)
                        )
                ));
    }

    private void recordFailure(ClaimedEmail email, UUID token, Exception ex) {
        boolean exhausted = email.attemptCount() >= MAX_ATTEMPTS;
        long delaySeconds = Math.min(1800L, 30L << Math.min(email.attemptCount() - 1, 6));
        var error = ex.getClass().getSimpleName() + ": " + (ex.getMessage() == null ? "delivery failed" : ex.getMessage());
        if (error.length() > 1000) error = error.substring(0, 1000);
        jdbc.update("""
                UPDATE terminko.appointment_email_outbox
                SET status = ?, next_attempt_at = CASE WHEN ? THEN NULL
                    ELSE now() + (? * interval '1 second') END,
                    leased_until = NULL, lease_token = NULL, last_error = ?
                WHERE id = ? AND status = 'PROCESSING' AND lease_token = ?
                """, exhausted ? "FAILED" : "RETRY", exhausted, delaySeconds, error, email.id(), token);
        log.warn("Email delivery failed for outbox id {} (attempt {}, next status {})",
                email.id(), email.attemptCount(), exhausted ? "FAILED" : "RETRY", ex);
    }

    private record ClaimedEmail(long id, int attemptCount, Long appointmentId,
                                Long doctorId, AppointmentEmailEvent event) {}
}
