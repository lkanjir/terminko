ALTER TABLE terminko.appointment_email_outbox
    DROP CONSTRAINT chk_appointment_email_outbox_event_type;
ALTER TABLE terminko.appointment_email_outbox
    ADD CONSTRAINT chk_appointment_email_outbox_event_type
        CHECK (event_type IN ('CONFIRMED', 'CANCELLED', 'RESCHEDULED', 'REMINDER'));

ALTER TABLE terminko.appointment_email_outbox
    DROP CONSTRAINT chk_appointment_email_outbox_status;
ALTER TABLE terminko.appointment_email_outbox
    ADD CONSTRAINT chk_appointment_email_outbox_status
        CHECK (status IN ('PENDING', 'PROCESSING', 'RETRY', 'SENT', 'FAILED', 'CANCELLED'));

ALTER TABLE terminko.appointment_email_outbox
    ADD COLUMN doctor_id BIGINT;

CREATE UNIQUE INDEX uq_appointment_email_reminder
    ON terminko.appointment_email_outbox (appointment_id, starts_at, recipient_email, doctor_id)
    WHERE event_type = 'REMINDER' AND status <> 'CANCELLED';
