package com.terminko.backend.scheduling.services;

import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.ScheduleOverrideRangeRequest;
import com.terminko.backend.scheduling.dtos.ScheduleOverrideRequest;
import com.terminko.backend.scheduling.dtos.ScheduleOverrideResponse;
import com.terminko.backend.scheduling.entity.DoctorScheduleOverride;
import com.terminko.backend.scheduling.entity.DoctorScheduleOverrideWindow;
import com.terminko.backend.scheduling.entity.ScheduleOverrideMode;
import com.terminko.backend.scheduling.repos.DoctorScheduleOverrideRepository;
import com.terminko.backend.shared.Ensurer;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

@Service
public class ScheduleOverrideService {
    private static final long MAX_OVERRIDE_RANGE_DAYS = 365;

    private final DoctorRepository doctorRepository;
    private final DoctorScheduleOverrideRepository overrideRepository;
    private final AvailabilityGenerationService availabilityGenerationService;
    private final SchedulingMapper mapper;
    private final Ensurer ensurer;

    public ScheduleOverrideService(DoctorRepository doctorRepository, DoctorScheduleOverrideRepository overrideRepository, AvailabilityGenerationService availabilityGenerationService, SchedulingMapper mapper, Ensurer ensurer) {
        this.doctorRepository = doctorRepository;
        this.overrideRepository = overrideRepository;
        this.availabilityGenerationService = availabilityGenerationService;
        this.mapper = mapper;
        this.ensurer = ensurer;
    }

    @Transactional(readOnly = true)
    public List<ScheduleOverrideResponse> getOverrides(Long doctorId, LocalDate from, LocalDate to) {
        ensurer.ensureDoctor(doctorId);
        validateDateRange(from, to);
        return overrideRepository.findByDoctorIdAndLocalDateBetween(doctorId, from, to).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public ScheduleOverrideResponse putOverride(Long doctorId, LocalDate localDate, ScheduleOverrideRequest request) {
        var doctor = ensurer.ensureDoctorForUpdate(doctorId);
        SchedulingValidation.validateOverride(request);

        var override = overrideRepository.findByDoctorIdAndLocalDate(doctorId, localDate)
                .orElseGet(() -> new DoctorScheduleOverride(doctor, localDate, request.mode(), request.reason()));
        applyRequest(override, request.mode(), request.reason(), request.windows());

        var saved = overrideRepository.saveAndFlush(override);
        availabilityGenerationService.regenerateDefaultHorizon(doctorId);
        return mapper.toResponse(saved);
    }

    @Transactional
    public List<ScheduleOverrideResponse> putOverrideRange(Long doctorId, ScheduleOverrideRangeRequest request) {
        var doctor = ensurer.ensureDoctorForUpdate(doctorId);
        validateDateRange(request.fromDate(), request.toDate());
        SchedulingValidation.validateOverride(new ScheduleOverrideRequest(
                request.mode(),
                request.reason(),
                request.windows()
        ));

        var existingByDate = new HashMap<LocalDate, DoctorScheduleOverride>();
        overrideRepository.findByDoctorIdAndLocalDateBetween(doctorId, request.fromDate(), request.toDate())
                .forEach(override -> existingByDate.put(override.getLocalDate(), override));

        var overrides = request.fromDate().datesUntil(request.toDate().plusDays(1))
                .map(localDate -> {
                    var override = existingByDate.getOrDefault(
                            localDate,
                            new DoctorScheduleOverride(doctor, localDate, request.mode(), request.reason())
                    );
                    applyRequest(override, request.mode(), request.reason(), request.windows());
                    return override;
                })
                .toList();

        var saved = overrideRepository.saveAllAndFlush(overrides);
        availabilityGenerationService.regenerateDefaultHorizon(doctorId);
        return saved.stream()
                .sorted(Comparator.comparing(DoctorScheduleOverride::getLocalDate))
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public void deleteOverride(Long doctorId, LocalDate localDate) {
        ensurer.ensureDoctorForUpdate(doctorId);
        var override = overrideRepository.findByDoctorIdAndLocalDate(doctorId, localDate)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule override not found for date: " + localDate));
        overrideRepository.delete(override);
        overrideRepository.flush();
        availabilityGenerationService.regenerateDefaultHorizon(doctorId);
    }

    private void validateDateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null)
            throw new BusinessValidationException("Override date range requires from and to dates.");
        if (to.isBefore(from))
            throw new BusinessValidationException("Override query to must be on or after from.");
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_OVERRIDE_RANGE_DAYS)
            throw new BusinessValidationException("Override date range must not exceed 366 days.");
    }

    private void applyRequest(DoctorScheduleOverride override, ScheduleOverrideMode mode, String reason, List<com.terminko.backend.scheduling.dtos.TimeWindowRequest> requestWindows) {
        override.update(mode, reason);
        var windows = SchedulingValidation.normalizedWindows(requestWindows).stream()
                .map(window -> new DoctorScheduleOverrideWindow(
                        window.startTime(),
                        window.endTime(),
                        window.endsNextDay()
                ))
                .toList();
        override.replaceWindows(windows);
    }
}
