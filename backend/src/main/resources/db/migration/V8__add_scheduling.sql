CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE terminko.doctors
    ADD COLUMN default_appointment_minutes INTEGER NOT NULL DEFAULT 30,
    ADD COLUMN time_zone TEXT NOT NULL DEFAULT 'Europe/Zagreb',
    ADD CONSTRAINT chk_doctors_default_appointment_minutes
        CHECK (default_appointment_minutes BETWEEN 5 AND 240),
    ADD CONSTRAINT chk_doctors_time_zone_not_blank
        CHECK (btrim(time_zone) <> '');

CREATE TYPE terminko.schedule_recurrence_type AS ENUM ('RRULE', 'DATES');
CREATE TYPE terminko.schedule_override_mode AS ENUM ('CLOSED', 'REPLACE', 'ADD');
CREATE TYPE terminko.appointment_status AS ENUM ('PENDING', 'CONFIRMED', 'CANCELLED', 'COMPLETED', 'NO_SHOW');
CREATE TYPE terminko.appointment_source AS ENUM ('ADMIN', 'AI_CALL', 'API');

CREATE TABLE terminko.doctor_schedule_rule_groups (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    doctor_id BIGINT NOT NULL,
    name TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT fk_schedule_rule_groups_doctor
      FOREIGN KEY (doctor_id)
          REFERENCES terminko.doctors(id)
          ON DELETE CASCADE,
    CONSTRAINT chk_schedule_rule_groups_name_not_blank
      CHECK (btrim(name) <> '')
);

CREATE INDEX idx_schedule_rule_groups_doctor
    ON terminko.doctor_schedule_rule_groups (doctor_id);

CREATE TABLE terminko.doctor_schedule_rules (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    doctor_id BIGINT NOT NULL,
    group_id BIGINT,
    name TEXT NOT NULL,
    recurrence_type terminko.schedule_recurrence_type NOT NULL,
    dtstart_date DATE NOT NULL,
    until_date DATE,
    rrule TEXT,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    ends_next_day BOOLEAN NOT NULL DEFAULT false,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT fk_schedule_rules_doctor
        FOREIGN KEY (doctor_id)
            REFERENCES terminko.doctors(id)
            ON DELETE CASCADE,
    CONSTRAINT fk_schedule_rules_group
        FOREIGN KEY (group_id)
            REFERENCES terminko.doctor_schedule_rule_groups(id)
            ON DELETE SET NULL,
    CONSTRAINT chk_schedule_rules_name_not_blank
        CHECK (btrim(name) <> ''),
    CONSTRAINT chk_schedule_rules_until
        CHECK (until_date IS NULL OR until_date >= dtstart_date),
    CONSTRAINT chk_schedule_rules_rrule_shape
        CHECK (
            (recurrence_type = 'RRULE' AND rrule IS NOT NULL AND btrim(rrule) <> '')
                OR (recurrence_type = 'DATES' AND rrule IS NULL)
            ),
    CONSTRAINT chk_schedule_rules_time_order
        CHECK (
            (ends_next_day = false AND end_time > start_time)
                OR (ends_next_day = true AND end_time <= start_time)
            )
);

CREATE INDEX idx_schedule_rules_doctor_active
    ON terminko.doctor_schedule_rules (doctor_id, is_active);

CREATE INDEX idx_schedule_rules_group
    ON terminko.doctor_schedule_rules (group_id);

CREATE INDEX idx_schedule_rules_dates
    ON terminko.doctor_schedule_rules (dtstart_date, until_date);

CREATE TABLE terminko.doctor_schedule_rule_dates (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    rule_id BIGINT NOT NULL,
    work_date DATE NOT NULL,

    CONSTRAINT fk_schedule_rule_dates_rule
     FOREIGN KEY (rule_id)
         REFERENCES terminko.doctor_schedule_rules(id)
         ON DELETE CASCADE,
    CONSTRAINT uq_schedule_rule_dates
     UNIQUE (rule_id, work_date)
);

CREATE INDEX idx_schedule_rule_dates_work_date
    ON terminko.doctor_schedule_rule_dates (work_date);

CREATE TABLE terminko.doctor_schedule_overrides (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    doctor_id BIGINT NOT NULL,
    local_date DATE NOT NULL,
    mode terminko.schedule_override_mode NOT NULL,
    reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT fk_schedule_overrides_doctor
        FOREIGN KEY (doctor_id)
            REFERENCES terminko.doctors(id)
            ON DELETE CASCADE,
    CONSTRAINT uq_schedule_overrides_doctor_date
        UNIQUE (doctor_id, local_date)
);

CREATE TABLE terminko.doctor_schedule_override_windows (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    override_id BIGINT NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    ends_next_day BOOLEAN NOT NULL DEFAULT false,

    CONSTRAINT fk_schedule_override_windows_override
       FOREIGN KEY (override_id)
           REFERENCES terminko.doctor_schedule_overrides(id)
           ON DELETE CASCADE,
    CONSTRAINT chk_override_windows_time_order
       CHECK (
           (ends_next_day = false AND end_time > start_time)
               OR (ends_next_day = true AND end_time <= start_time)
           )
);

CREATE INDEX idx_schedule_override_windows_override
    ON terminko.doctor_schedule_override_windows (override_id);

CREATE TABLE terminko.doctor_availability_windows (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    doctor_id BIGINT NOT NULL,
    local_date DATE NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    generated_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT fk_availability_windows_doctor
      FOREIGN KEY (doctor_id)
          REFERENCES terminko.doctors(id)
          ON DELETE CASCADE,
    CONSTRAINT chk_availability_windows_order
      CHECK (ends_at > starts_at),
    CONSTRAINT uq_availability_windows_exact
      UNIQUE (doctor_id, starts_at, ends_at),
    CONSTRAINT ex_availability_windows_no_overlap
      EXCLUDE USING gist (
      doctor_id WITH =,
      tstzrange(starts_at, ends_at, '[)') WITH &&
      )
);

CREATE INDEX idx_availability_windows_doctor_starts
    ON terminko.doctor_availability_windows (doctor_id, starts_at);

CREATE INDEX idx_availability_windows_local_date
    ON terminko.doctor_availability_windows (local_date);

CREATE INDEX idx_availability_windows_range
    ON terminko.doctor_availability_windows (starts_at, ends_at);

CREATE TABLE terminko.appointments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    doctor_id BIGINT NOT NULL,
    call_id BIGINT,
    patient_name TEXT,
    patient_phone TEXT,
    reason TEXT,
    source terminko.appointment_source NOT NULL DEFAULT 'API',
    status terminko.appointment_status NOT NULL DEFAULT 'CONFIRMED',
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    local_date DATE NOT NULL,
    idempotency_key TEXT,
    cancelled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT fk_appointments_doctor
       FOREIGN KEY (doctor_id)
           REFERENCES terminko.doctors(id)
           ON DELETE RESTRICT,
    CONSTRAINT fk_appointments_call
       FOREIGN KEY (call_id)
           REFERENCES terminko.calls(id)
           ON DELETE SET NULL,
    CONSTRAINT chk_appointments_order
       CHECK (ends_at > starts_at)
);

CREATE INDEX idx_appointments_doctor_starts
    ON terminko.appointments (doctor_id, starts_at);

CREATE INDEX idx_appointments_status
    ON terminko.appointments (status);

CREATE UNIQUE INDEX uq_appointments_idempotency_key
    ON terminko.appointments (idempotency_key)
    WHERE idempotency_key IS NOT NULL;

ALTER TABLE terminko.appointments
    ADD CONSTRAINT ex_appointments_no_active_overlap
        EXCLUDE USING gist (
        doctor_id WITH =,
        tstzrange(starts_at, ends_at, '[)') WITH &&
        )
        WHERE (status IN ('PENDING', 'CONFIRMED'));