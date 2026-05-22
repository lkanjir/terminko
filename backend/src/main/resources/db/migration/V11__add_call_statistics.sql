CREATE TABLE terminko.call_statistics (
    id BIGINT NOT NULL,
    completed_call_count BIGINT NOT NULL DEFAULT 0,
    total_duration_seconds BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT pk_call_statistics PRIMARY KEY (id),
    CONSTRAINT chk_call_statistics_single_row CHECK (id = 1),
    CONSTRAINT chk_call_statistics_completed_call_count_non_negative CHECK (completed_call_count >= 0),
    CONSTRAINT chk_call_statistics_total_duration_seconds_non_negative CHECK (total_duration_seconds >= 0)
);

INSERT INTO terminko.call_statistics (
    id,
    completed_call_count,
    total_duration_seconds
)
SELECT
    1,
    COUNT(*)::BIGINT,
    COALESCE(SUM(duration_seconds), 0)::BIGINT
FROM terminko.calls
WHERE status = 'COMPLETED'
  AND duration_seconds IS NOT NULL;