ALTER TABLE terminko.doctors
    ADD COLUMN email TEXT,
    ADD COLUMN phone_number TEXT,
    ADD CONSTRAINT chk_doctors_email_not_blank
        CHECK (email IS NULL OR btrim(email) <> ''),
    ADD CONSTRAINT chk_doctors_phone_number_not_blank
        CHECK (phone_number IS NULL OR btrim(phone_number) <> '');

CREATE TABLE terminko.doctor_specializations (
    doctor_id BIGINT NOT NULL,
    specialization_id BIGINT NOT NULL,

    CONSTRAINT pk_doctor_specializations
        PRIMARY KEY (doctor_id, specialization_id),
    CONSTRAINT fk_doctor_specializations_doctor
        FOREIGN KEY (doctor_id)
            REFERENCES terminko.doctors(id)
            ON DELETE CASCADE,
    CONSTRAINT fk_doctor_specializations_specialization
        FOREIGN KEY (specialization_id)
            REFERENCES terminko.specializations(id)
            ON DELETE RESTRICT
);

INSERT INTO terminko.doctor_specializations (doctor_id, specialization_id)
SELECT id, specialization_id
FROM terminko.doctors;

CREATE INDEX idx_doctor_specializations_specialization
    ON terminko.doctor_specializations (specialization_id);

DROP INDEX IF EXISTS terminko.doctors_specialization_id_idx;

ALTER TABLE terminko.doctors
    DROP CONSTRAINT IF EXISTS doctors_specializations_fk,
    DROP COLUMN specialization_id;
