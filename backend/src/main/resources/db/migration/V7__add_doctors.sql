-- DROP TABLE terminko.doctors;

CREATE TABLE terminko.doctors (
                                  id int8 GENERATED ALWAYS AS IDENTITY( INCREMENT BY 1 MINVALUE 1 MAXVALUE 9223372036854775807 START 1 CACHE 1 NO CYCLE) NOT NULL,
                                  full_name text NOT NULL,
                                  is_active bool DEFAULT true NOT NULL,
                                  created_at timestamptz DEFAULT now() NOT NULL,
                                  updated_at timestamptz DEFAULT now() NOT NULL,
                                  specialization_id int8 NOT NULL,
                                  address text NOT NULL,
                                  CONSTRAINT doctors_pkey PRIMARY KEY (id)
);
CREATE INDEX doctors_is_active_idx ON terminko.doctors USING btree (is_active);
CREATE INDEX doctors_specialization_id_idx ON terminko.doctors USING btree (specialization_id);


-- terminko.doctors foreign keys

ALTER TABLE terminko.doctors ADD CONSTRAINT doctors_specializations_fk FOREIGN KEY (specialization_id) REFERENCES terminko.specializations(id) ON DELETE RESTRICT ON UPDATE RESTRICT;