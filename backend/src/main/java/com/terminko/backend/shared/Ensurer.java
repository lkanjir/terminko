package com.terminko.backend.shared;

import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Component;

@Component
public class Ensurer {
    private final DoctorRepository doctorRepository;

    public Ensurer(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    public Doctor ensureDoctor(Long doctorId) {
        return doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found: " + doctorId));
    }

    public Doctor ensureDoctorForUpdate(Long doctorId) {
        return doctorRepository.findByIdForUpdate(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found: " + doctorId));
    }
}
