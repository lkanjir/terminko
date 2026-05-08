package com.terminko.backend.doctors;

import com.terminko.backend.specializations.Specialization;

import java.time.OffsetDateTime;

public record DoctorResponse(Long id, String full_name, boolean is_active, OffsetDateTime created_at, OffsetDateTime updated_at,
                             Specialization specialization, String address) {

}
