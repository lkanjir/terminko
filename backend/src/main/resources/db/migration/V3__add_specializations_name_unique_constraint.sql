DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conrelid = 'terminko.specializations'::regclass
          AND conname = 'uk_specializations_name'
    ) THEN
        ALTER TABLE terminko.specializations
            ADD CONSTRAINT uk_specializations_name UNIQUE (name);
    END IF;
END $$;
