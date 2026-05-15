package com.terminko.backend.doctors;

import com.terminko.backend.scheduling.services.AvailabilityGenerationService;
import com.terminko.backend.shared.PageResponse;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import com.terminko.backend.specializations.Specialization;
import com.terminko.backend.specializations.SpecializationRepository;
import com.terminko.backend.specializations.SpecializationResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.ZoneId;

@Service
public class DoctorService {
    private final DoctorRepository doctorRepository;
    private final SpecializationRepository specializationRepository;
    private final AvailabilityGenerationService availabilityGenerationService;

    public DoctorService(DoctorRepository doctorRepository, DoctorMapper doctorMapper, SpecializationRepository specializationRepository, AvailabilityGenerationService availabilityGenerationService){
        this.doctorRepository=doctorRepository;
        this.specializationRepository = specializationRepository;
        this.availabilityGenerationService = availabilityGenerationService;
    }

    public PageResponse<DoctorResponse> getAllDoctors(Pageable pageable){
        Page<DoctorResponse> page = doctorRepository.findAll(pageable).map(this::toResponse);
        return PageResponse.from(page);
    }

    public DoctorResponse getDoctorById(Long id){
        return doctorRepository.findById(id).map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor " + id + " not found"));
    }

    @Transactional
    public DoctorResponse createDoctor(DoctorCreateRequest doctorCreateRequest){
        var specialization = getSpecialization(doctorCreateRequest.specializationId());
        validateSchedulingDefaults(doctorCreateRequest.defaultAppointmentMinutes(), doctorCreateRequest.timeZone());
        var doctor = doctorRepository.save(
                new Doctor(
                        doctorCreateRequest.fullName(),
                        doctorCreateRequest.address(),
                        specialization,
                        doctorCreateRequest.defaultAppointmentMinutes(),
                        doctorCreateRequest.timeZone()
                )
        );

        return toResponse(doctor);
    }

    @Transactional
    public DoctorResponse updateDoctor(Long id, DoctorCreateRequest doctorCreateRequest){
        var doctor = doctorRepository.findByIdForUpdate(id).orElseThrow(()->new ResourceNotFoundException("Doctor "+id+" not found"));
        var specialization = getSpecialization(doctorCreateRequest.specializationId());
        validateSchedulingDefaults(doctorCreateRequest.defaultAppointmentMinutes(), doctorCreateRequest.timeZone());
        doctor.update(
                doctorCreateRequest.fullName(),
                doctorCreateRequest.address(),
                specialization,
                doctorCreateRequest.defaultAppointmentMinutes(),
                doctorCreateRequest.timeZone()
        );
        doctorRepository.saveAndFlush(doctor);
        availabilityGenerationService.regenerateDefaultHorizon(id);
        return toResponse(doctor);
    }

    @Transactional
    public void deleteDoctor(Long id){
        var doctor = doctorRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Doctor "+id+" not found"));
        doctorRepository.delete(doctor);
    }

    private Specialization getSpecialization(Long id) {
        return specializationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specialization not found: " + id));
    }

    private void validateSchedulingDefaults(Integer defaultAppointmentMinutes, String timeZone) {
        if (defaultAppointmentMinutes < 5 || defaultAppointmentMinutes > 240 || defaultAppointmentMinutes % 5 != 0) {
            throw new BusinessValidationException("Default appointment duration must be between 5 and 240 minutes and divisible by 5.");
        }

        try {
            ZoneId.of(timeZone);
        } catch (DateTimeException ex) {
            throw new BusinessValidationException("Invalid doctor time zone: " + timeZone);
        }
    }

    private DoctorResponse toResponse(Doctor doctor){
        var specialization = doctor.getSpecialization();
        var specializationResponse = new SpecializationResponse(
                specialization.getId(),
                specialization.getName(),
                specialization.getDescription(),
                specialization.getCreatedAt(),
                specialization.getUpdatedAt()
        );

        return new DoctorResponse(
                doctor.getId(),
                doctor.getFullName(),
                doctor.isActive(),
                doctor.getCreatedAt(),
                doctor.getUpdatedAt(),
                specializationResponse,
                doctor.getAddress(),
                doctor.getDefaultAppointmentMinutes(),
                doctor.getTimeZone()
        );
    }

}
