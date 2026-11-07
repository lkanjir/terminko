package com.terminko.backend.doctors;

import com.terminko.backend.scheduling.entity.ScheduleOverrideMode;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleOverrideRepository;
import com.terminko.backend.scheduling.services.AvailabilityGenerationService;
import com.terminko.backend.shared.DateTimeExtensions;
import com.terminko.backend.shared.PageResponse;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import com.terminko.backend.specializations.Specialization;
import com.terminko.backend.specializations.SpecializationRepository;
import com.terminko.backend.specializations.SpecializationResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class DoctorService {
    private final DoctorRepository doctorRepository;
    private final SpecializationRepository specializationRepository;
    private final AvailabilityGenerationService availabilityGenerationService;
    private final DoctorAvailabilityWindowRepository  availabilityWindowRepository;
    private final DoctorScheduleOverrideRepository scheduleOverrideRepository;
    private final AppointmentRepository appointmentRepository;

    public DoctorService(DoctorRepository doctorRepository, SpecializationRepository specializationRepository, AvailabilityGenerationService availabilityGenerationService, DoctorAvailabilityWindowRepository availabilityWindowRepository, DoctorScheduleOverrideRepository scheduleOverrideRepository, AppointmentRepository appointmentRepository){
        this.doctorRepository=doctorRepository;
        this.specializationRepository = specializationRepository;
        this.availabilityGenerationService = availabilityGenerationService;
        this.availabilityWindowRepository = availabilityWindowRepository;
        this.scheduleOverrideRepository = scheduleOverrideRepository;
        this.appointmentRepository = appointmentRepository;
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
        var specializations = getSpecializations(doctorCreateRequest);
        validateSchedulingDefaults(doctorCreateRequest.defaultAppointmentMinutes(), doctorCreateRequest.timeZone());
        var doctor = doctorRepository.save(
                new Doctor(
                        doctorCreateRequest.fullName(),
                        doctorCreateRequest.address(),
                        normalize(doctorCreateRequest.email()),
                        normalize(doctorCreateRequest.phoneNumber()),
                        specializations,
                        doctorCreateRequest.defaultAppointmentMinutes(),
                        doctorCreateRequest.timeZone()
                )
        );

        return toResponse(doctor);
    }

    @Transactional
    public DoctorResponse updateDoctor(Long id, DoctorCreateRequest doctorCreateRequest){
        var doctor = doctorRepository.findByIdForUpdate(id).orElseThrow(()->new ResourceNotFoundException("Doctor "+id+" not found"));
        var specializations = getSpecializations(doctorCreateRequest);
        validateSchedulingDefaults(doctorCreateRequest.defaultAppointmentMinutes(), doctorCreateRequest.timeZone());
        doctor.update(
                doctorCreateRequest.fullName(),
                doctorCreateRequest.address(),
                normalize(doctorCreateRequest.email()),
                normalize(doctorCreateRequest.phoneNumber()),
                specializations,
                doctorCreateRequest.defaultAppointmentMinutes(),
                doctorCreateRequest.timeZone()
        );
        doctorRepository.saveAndFlush(doctor);
        availabilityGenerationService.regenerateDefaultHorizon(id);
        return toResponse(doctor);
    }

    @Transactional
    public DoctorResponse updateActive(Long id, boolean active) {
        var doctor = doctorRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor " + id + " not found"));
        if (doctor.isActive() != active) {
            if (!active && appointmentRepository.hasFutureBlockingAppointment(
                    id,
                    List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED),
                    OffsetDateTime.now())) {
                throw new BusinessValidationException("Doctor has future appointments and cannot be deactivated.");
            }
            doctor.setActive(active);
            doctorRepository.saveAndFlush(doctor);
            if (active) {
                availabilityGenerationService.regenerateDefaultHorizon(id);
            }
        }
        return toResponse(doctor);
    }

    @Transactional
    public void deleteDoctor(Long id){
        var doctor = doctorRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Doctor "+id+" not found"));
        doctorRepository.delete(doctor);
    }

    private Set<Specialization> getSpecializations(DoctorCreateRequest request) {
        var specializationIds = normalizeSpecializationIds(request);
        var specializations = specializationRepository.findAllById(specializationIds);

        if (specializations.size() != specializationIds.size()) {
            var foundIds = specializations.stream().map(Specialization::getId).collect(java.util.stream.Collectors.toSet());
            var missingId = specializationIds.stream()
                    .filter(id -> !foundIds.contains(id))
                    .findFirst()
                    .orElseThrow();
            throw new ResourceNotFoundException("Specialization not found: " + missingId);
        }

        var byId = specializations.stream()
                .collect(java.util.stream.Collectors.toMap(Specialization::getId, specialization -> specialization));
        var ordered = new LinkedHashSet<Specialization>();
        specializationIds.forEach(id -> ordered.add(byId.get(id)));
        return ordered;
    }

    private List<Long> normalizeSpecializationIds(DoctorCreateRequest request) {
        var ids = new LinkedHashSet<Long>();
        ids.addAll(request.specializationIds());
        if (ids.isEmpty()) {
            throw new BusinessValidationException("Doctor requires at least one specialization.");
        }
        return ids.stream().toList();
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
        var specializations = doctor.getSpecializations().stream()
                .map(this::toSpecializationResponse)
                .toList();
        var primarySpecialization = specializations.getFirst();

        return new DoctorResponse(
                doctor.getId(),
                doctor.getFullName(),
                doctor.isActive(),
                doctor.getCreatedAt(),
                doctor.getUpdatedAt(),
                primarySpecialization,
                specializations,
                doctor.getAddress(),
                doctor.getEmail(),
                doctor.getPhoneNumber(),
                doctor.getDefaultAppointmentMinutes(),
                doctor.getTimeZone()
        );
    }

    private SpecializationResponse toSpecializationResponse(Specialization specialization) {
        return new SpecializationResponse(
                specialization.getId(),
                specialization.getName(),
                specialization.getDescription(),
                specialization.getCreatedAt(),
                specialization.getUpdatedAt()
        );
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    public Long getCount() {
        return doctorRepository.count();
    }

    @Transactional(readOnly = true)
    public long getWorkingCount(){
        return availabilityWindowRepository.countWorkingDoctors(OffsetDateTime.now(DateTimeExtensions.DEFAULT_ZONE));
    }

    @Transactional(readOnly = true)
    public long getOnLeaveCount(){
        return scheduleOverrideRepository.countDoctorsOnLeave(LocalDate.now(DateTimeExtensions.DEFAULT_ZONE), ScheduleOverrideMode.CLOSED);
    }
}
