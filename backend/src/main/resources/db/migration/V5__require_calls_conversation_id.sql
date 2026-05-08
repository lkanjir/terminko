UPDATE terminko.calls
SET eleven_labs_conversation_id = btrim(eleven_labs_conversation_id)
WHERE eleven_labs_conversation_id IS NOT NULL;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM terminko.calls
        WHERE eleven_labs_conversation_id IS NULL
           OR eleven_labs_conversation_id = ''
    ) THEN
        RAISE EXCEPTION
            'Cannot enforce non-blank eleven_labs_conversation_id because existing rows contain null or blank values.';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM (
            SELECT eleven_labs_conversation_id
            FROM terminko.calls
            GROUP BY eleven_labs_conversation_id
            HAVING count(*) > 1
        ) duplicates
    ) THEN
        RAISE EXCEPTION
            'Cannot enforce non-blank eleven_labs_conversation_id because normalized values are duplicated.';
    END IF;
END $$;

ALTER TABLE terminko.calls
    ALTER COLUMN eleven_labs_conversation_id SET NOT NULL;

ALTER TABLE terminko.calls
    ADD CONSTRAINT chk_calls_eleven_labs_conversation_id_not_blank
    CHECK (btrim(eleven_labs_conversation_id) <> '');
