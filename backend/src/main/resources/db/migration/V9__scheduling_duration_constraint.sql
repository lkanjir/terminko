ALTER TABLE terminko.doctors
    DROP CONSTRAINT chk_doctors_default_appointment_minutes,
    ADD CONSTRAINT chk_doctors_default_appointment_minutes
        CHECK (
            default_appointment_minutes BETWEEN 5 AND 240
                AND default_appointment_minutes % 5 = 0
            );