CREATE TABLE terminko.appointment_email_outbox (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    appointment_id BIGINT,
    event_type VARCHAR(20) NOT NULL,
    recipient_email VARCHAR(320) NOT NULL,
    patient_name VARCHAR(200),
    doctor_name VARCHAR(100) NOT NULL,
    doctor_time_zone VARCHAR(100) NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ DEFAULT now(),
    leased_until TIMESTAMPTZ,
    lease_token UUID,
    sent_at TIMESTAMPTZ,
    last_error VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_appointment_email_outbox_appointment FOREIGN KEY (appointment_id)
        REFERENCES terminko.appointments(id) ON DELETE SET NULL,
    CONSTRAINT chk_appointment_email_outbox_event_type
        CHECK (event_type IN ('CONFIRMED', 'CANCELLED', 'RESCHEDULED')),
    CONSTRAINT chk_appointment_email_outbox_status
        CHECK (status IN ('PENDING', 'PROCESSING', 'RETRY', 'SENT', 'FAILED')),
    CONSTRAINT chk_appointment_email_outbox_attempt_count CHECK (attempt_count >= 0)
);

CREATE INDEX idx_appointment_email_outbox_due
    ON terminko.appointment_email_outbox (next_attempt_at, id)
    WHERE status IN ('PENDING', 'RETRY');

CREATE INDEX idx_appointment_email_outbox_lease
    ON terminko.appointment_email_outbox (leased_until, id)
    WHERE status = 'PROCESSING';

CREATE INDEX idx_appointment_email_outbox_appointment
    ON terminko.appointment_email_outbox (appointment_id, id);
