CREATE TYPE terminko.call_message_speaker AS ENUM (
    'CALLER',
    'AGENT',
    'SYSTEM'
    );

CREATE TABLE terminko.call_messages (
    id BIGINT GENERATED ALWAYS AS IDENTITY,
    call_id BIGINT NOT NULL,
    sequence_no INTEGER NOT NULL,
    speaker terminko.call_message_speaker NOT NULL,
    text_content TEXT NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT pk_call_messages PRIMARY KEY (id),
    CONSTRAINT fk_call_messages_call
        FOREIGN KEY (call_id)
            REFERENCES terminko.calls(id)
            ON DELETE CASCADE,
    CONSTRAINT uq_call_messages_call_sequence UNIQUE (call_id, sequence_no),
    CONSTRAINT chk_call_messages_sequence_positive CHECK (sequence_no > 0),
    CONSTRAINT chk_call_messages_text_not_blank CHECK (btrim(text_content) <> '')
);

CREATE INDEX idx_call_messages_call_occurred_at
    ON terminko.call_messages (call_id, occurred_at);