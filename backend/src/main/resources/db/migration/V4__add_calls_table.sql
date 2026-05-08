CREATE TYPE terminko.call_status AS ENUM (
    'CREATED',
    'IN_PROGRESS',
    'COMPLETED',
    'FAILED',
    'MISSED'
    );

CREATE TABLE terminko.calls (
    id BIGINT GENERATED ALWAYS AS IDENTITY,
    eleven_labs_conversation_id TEXT,
    caller_phone TEXT,
    status terminko.call_status NOT NULL DEFAULT 'CREATED',
    started_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    duration_seconds INTEGER,
    summary TEXT,
    outcome TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT pk_calls PRIMARY KEY (id),
    CONSTRAINT uq_calls_eleven_labs_conversation_id UNIQUE (eleven_labs_conversation_id),
    CONSTRAINT chk_calls_duration_seconds_non_negative CHECK (
        duration_seconds IS NULL OR duration_seconds >= 0
        ),
    CONSTRAINT chk_calls_ended_at_not_before_started_at CHECK (
        started_at IS NULL OR ended_at IS NULL OR ended_at >= started_at
        )
);

CREATE INDEX idx_calls_status_started_at
    ON terminko.calls (status, started_at);

CREATE INDEX idx_calls_caller_phone
    ON terminko.calls (caller_phone);