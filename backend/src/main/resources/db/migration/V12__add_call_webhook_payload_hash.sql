ALTER TABLE terminko.calls
    ADD COLUMN webhook_payload_sha256 VARCHAR(64),
    ADD CONSTRAINT chk_calls_webhook_payload_sha256
        CHECK (webhook_payload_sha256 IS NULL OR webhook_payload_sha256 ~ '^[0-9a-f]{64}$');
