package com.terminko.backend.voice;

import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.shared.PageResponse;
import com.terminko.backend.specializations.Specialization;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VoiceDoctorService {
    private final DoctorRepository doctorRepository;

    public VoiceDoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<VoiceDoctorResponse> getAllDoctors(Pageable pageable) {
        var page = doctorRepository.findAll(pageable).map(this::toResponse);
        return PageResponse.from(page);
    }

    private VoiceDoctorResponse toResponse(Doctor doctor) {
        var specializations = doctor.getSpecializations().stream()
                .map(Specialization::getName)
                .toList();

        return new VoiceDoctorResponse(
                doctor.getId(),
                doctor.getFullName(),
                doctor.getAddress(),
                doctor.getEmail(),
                doctor.getPhoneNumber(),
                specializations
        );
    }
}
