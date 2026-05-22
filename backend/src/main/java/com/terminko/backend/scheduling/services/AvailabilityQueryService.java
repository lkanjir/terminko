package com.terminko.backend.scheduling.services;

import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.scheduling.dtos.AvailabilityDoctorResponse;
import com.terminko.backend.scheduling.dtos.AvailabilitySlotResponse;
import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.shared.DateTimeExtensions;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.specializations.Specialization;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AvailabilityQueryService {
    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 200;
    private static final List<AppointmentStatus> BLOCKING_STATUSES = List.of(
            AppointmentStatus.PENDING,
            AppointmentStatus.CONFIRMED
    );

    private final DoctorAvailabilityWindowRepository availabilityWindowRepository;
    private final AppointmentRepository appointmentRepository;
    private final DateTimeExtensions  dateTimeExtensions;

    public AvailabilityQueryService(DoctorAvailabilityWindowRepository availabilityWindowRepository, AppointmentRepository appointmentRepository, DateTimeExtensions dateTimeExtensions) {
        this.availabilityWindowRepository = availabilityWindowRepository;
        this.appointmentRepository = appointmentRepository;
        this.dateTimeExtensions = dateTimeExtensions;
    }

    @Transactional(readOnly = true)
    public List<AvailabilitySlotResponse> getAvailability(
            Long doctorId,
            Long specializationId,
            OffsetDateTime from,
            OffsetDateTime to,
            Integer durationMinutes,
            Integer limit
    ) {
        validateQuery(from, to);
        return buildSlots(doctorId, specializationId, from, to, durationMinutes, normalizeLimit(limit));
    }

    @Transactional(readOnly = true)
    public List<AvailabilityDoctorResponse> getAvailableDoctors(
            Long specializationId,
            OffsetDateTime from,
            OffsetDateTime to,
            Integer durationMinutes,
            Integer limit
    ) {
        validateQuery(from, to);
        var slots = buildSlots(null, specializationId, from, to, durationMinutes, Integer.MAX_VALUE);
        var byDoctor = new LinkedHashMap<Long, AvailabilitySlotResponse>();
        for (var slot : slots) byDoctor.putIfAbsent(slot.doctorId(), slot);

        return byDoctor.values().stream()
                .limit(normalizeLimit(limit))
                .map(slot -> new AvailabilityDoctorResponse(
                        slot.doctorId(),
                        slot.doctorName(),
                        slot.specializationId(),
                        slot.specializationName(),
                        slot.startsAt(),
                        slot.endsAt(),
                        slot.durationMinutes()
                ))
                .toList();
    }

    private void validateQuery(OffsetDateTime from, OffsetDateTime to) {
        if (!to.isAfter(from))
            throw new BusinessValidationException("Query to must be after from.");
        if (Duration.between(from, to).toDays() > 31)
            throw new BusinessValidationException("Availability query range must not exceed 31 days.");
    }

    private List<AvailabilitySlotResponse> buildSlots(
            Long doctorId,
            Long specializationId,
            OffsetDateTime from,
            OffsetDateTime to,
            Integer requestedDurationMinutes,
            int limit
    ) {
        var windows = availabilityWindowRepository.findCandidateWindows(doctorId, specializationId, from, to);
        if (windows.isEmpty()) return List.of();

        var doctorIds = windows.stream()
                .map(window -> window.getDoctor().getId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        var appointmentsByDoctor = appointmentRepository
                .findBlockingAppointments(doctorIds, BLOCKING_STATUSES, from, to)
                .stream()
                .collect(HashMap<Long, List<Appointment>>::new, (map, appointment) -> map
                        .computeIfAbsent(appointment.getDoctor().getId(), ignored -> new ArrayList<>())
                        .add(appointment), HashMap::putAll);

        var slots = new ArrayList<AvailabilitySlotResponse>();
        for (var window : windows) {
            var doctor = window.getDoctor();
            var duration = requestedDurationMinutes == null ? doctor.getDefaultAppointmentMinutes() : requestedDurationMinutes;
            SchedulingValidation.validateDuration(duration);

            var zone = ZoneId.of(doctor.getTimeZone());
            var cursor = alignUp(dateTimeExtensions.max(from, window.getStartsAt()), zone);
            var latestEnd = dateTimeExtensions.min(to, window.getEndsAt());
            while (!cursor.plusMinutes(duration).toOffsetDateTime().isAfter(latestEnd)) {
                var slotStart = cursor.toOffsetDateTime();
                var slotEnd = cursor.plusMinutes(duration).toOffsetDateTime();
                if (!overlaps(appointmentsByDoctor.getOrDefault(doctor.getId(), List.of()), slotStart, slotEnd)) {
                    var specialization = resolveSpecialization(doctor, specializationId);
                    slots.add(new AvailabilitySlotResponse(
                            doctor.getId(),
                            doctor.getFullName(),
                            specialization.getId(),
                            specialization.getName(),
                            slotStart,
                            slotEnd,
                            duration
                    ));
                }
                cursor = cursor.plusMinutes(15);
            }
        }
        return slots.stream()
                .sorted(Comparator.comparing(AvailabilitySlotResponse::startsAt)
                        .thenComparing(AvailabilitySlotResponse::doctorName)
                        .thenComparing(AvailabilitySlotResponse::doctorId))
                .limit(limit)
                .toList();
    }

    private Specialization resolveSpecialization(Doctor doctor, Long specializationId) {
        if (specializationId != null) {
            return doctor.getSpecializations().stream()
                    .filter(specialization -> specialization.getId().equals(specializationId))
                    .findFirst()
                    .orElseThrow(() -> new BusinessValidationException("Doctor does not have specialization: " + specializationId));
        }

        return doctor.getSpecializations().stream()
                .findFirst()
                .orElseThrow(() -> new BusinessValidationException("Doctor requires at least one specialization."));
    }

    private ZonedDateTime alignUp(OffsetDateTime value, ZoneId zone) {
        var local = value.atZoneSameInstant(zone);
        var hasSubMinutePrecision = local.getSecond() != 0 || local.getNano() != 0;
        local = local.withSecond(0).withNano(0);
        if (hasSubMinutePrecision)
            local = local.plusMinutes(1);
        var remainder = local.getMinute() % 15;
        if (remainder != 0)
            local = local.plusMinutes(15 - remainder);
        return local;
    }

    private boolean overlaps(List<Appointment> appointments, OffsetDateTime startsAt, OffsetDateTime endsAt) {
        return appointments.stream()
                .anyMatch(appointment -> appointment.getEndsAt().isAfter(startsAt)
                        && appointment.getStartsAt().isBefore(endsAt));
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null) return DEFAULT_LIMIT;
        if (limit < 1 || limit > MAX_LIMIT) throw new BusinessValidationException("Limit must be between 1 and 200.");
        return limit;
    }
}
