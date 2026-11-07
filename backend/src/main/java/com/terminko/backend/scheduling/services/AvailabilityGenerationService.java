package com.terminko.backend.scheduling.services;

import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.entity.*;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleOverrideRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleRuleRepository;
import com.terminko.backend.shared.DateTimeExtensions;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import net.fortuna.ical4j.model.Recur;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
public class AvailabilityGenerationService {
    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRuleRepository ruleRepository;
    private final DoctorScheduleOverrideRepository overrideRepository;
    private final DoctorAvailabilityWindowRepository availabilityWindowRepository;
    private final AppointmentRepository appointmentRepository;
    private final DateTimeExtensions  dateTimeExtensions;

    public AvailabilityGenerationService(
            DoctorRepository doctorRepository,
            DoctorScheduleRuleRepository ruleRepository,
            DoctorScheduleOverrideRepository overrideRepository,
            DoctorAvailabilityWindowRepository availabilityWindowRepository,
            AppointmentRepository appointmentRepository,
            DateTimeExtensions dateTimeExtensions
    ) {
        this.doctorRepository = doctorRepository;
        this.ruleRepository = ruleRepository;
        this.overrideRepository = overrideRepository;
        this.availabilityWindowRepository = availabilityWindowRepository;
        this.appointmentRepository = appointmentRepository;
        this.dateTimeExtensions = dateTimeExtensions;
    }

    @Transactional
    public void regenerateDefaultHorizon(Long doctorId) {
        var doctor = getDoctorForUpdate(doctorId);
        var today = LocalDate.now(ZoneId.of(doctor.getTimeZone()));
        // A shift that starts yesterday can still cover the start of today.
        regenerateDoctor(doctorId, today.minusDays(1), today.plusMonths(6));
    }

    @Transactional
    public void regenerateDoctor(Long doctorId, LocalDate fromDate, LocalDate toDate) {
        var doctor = getDoctorForUpdate(doctorId);
        var zone = ZoneId.of(doctor.getTimeZone());

        // A merged row may contain shifts from many source dates while retaining only
        // the first localDate. Rebuild its entire connected component before deleting
        // by localDate, or a partial refresh can leave stale availability behind.
        var existing = availabilityWindowRepository.findByDoctorId(doctorId);
        var requestedStart = fromDate.atStartOfDay(zone).toOffsetDateTime();
        var requestedEnd = toDate.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
        var replacementFrom = fromDate;
        var replacementTo = toDate;
        List<GeneratedWindow> merged;
        while (true) {
            merged = generateWindows(doctor, zone, replacementFrom, replacementTo);
            var nextFrom = replacementFrom;
            var nextTo = replacementTo;
            for (var row : existing) {
                boolean taggedForReplacement = !row.getLocalDate().isBefore(replacementFrom)
                        && !row.getLocalDate().isAfter(replacementTo);
                boolean crossesRequestedDates = row.getStartsAt().isBefore(requestedEnd)
                        && row.getEndsAt().isAfter(requestedStart);
                boolean connectsToGenerated = merged.stream().anyMatch(window ->
                        !row.getStartsAt().isAfter(window.endsAt())
                                && !row.getEndsAt().isBefore(window.startsAt()));
                if (!taggedForReplacement && !crossesRequestedDates && !connectsToGenerated) continue;

                var rowStartDate = row.getStartsAt().atZoneSameInstant(zone).toLocalDate();
                var rowEndDate = row.getEndsAt().minusNanos(1).atZoneSameInstant(zone).toLocalDate();
                nextFrom = min(nextFrom, min(row.getLocalDate(), min(rowStartDate, rowEndDate)));
                nextTo = max(nextTo, max(row.getLocalDate(), max(rowStartDate, rowEndDate)));
            }
            if (nextFrom.equals(replacementFrom) && nextTo.equals(replacementTo)) break;
            replacementFrom = nextFrom;
            replacementTo = nextTo;
        }

        ensureExistingBookingsRemainAvailable(doctorId, replacementFrom, replacementTo, merged);
        availabilityWindowRepository.deleteForDoctorAndDateRange(doctorId, replacementFrom, replacementTo);
        availabilityWindowRepository.flush();
        availabilityWindowRepository.saveAll(merged.stream()
                .map(window -> new DoctorAvailabilityWindow(doctor, window.localDate(), window.startsAt(), window.endsAt()))
                .toList());
    }

    private List<GeneratedWindow> generateWindows(Doctor doctor, ZoneId zone,
                                                  LocalDate fromDate, LocalDate toDate) {
        var doctorId = doctor.getId();

        var windowsByDate = new TreeMap<LocalDate, List<LocalWindow>>();
        for (var rule : ruleRepository.findByDoctorIdAndActiveTrueOrderById(doctorId)) {
            expandRule(rule, fromDate, toDate).forEach(localDate -> windowsByDate
                    .computeIfAbsent(localDate, ignored -> new ArrayList<>())
                    .add(new LocalWindow(rule.getStartTime(), rule.getEndTime(), rule.isEndsNextDay())));
        }

        var overrides = overrideRepository.findByDoctorIdAndLocalDateBetween(doctorId, fromDate, toDate);
        for (var override : overrides) {
            switch (override.getMode()) {
                case CLOSED -> windowsByDate.put(override.getLocalDate(), new ArrayList<>());
                case REPLACE -> windowsByDate.put(override.getLocalDate(), override.getWindows().stream()
                        .map(window -> new LocalWindow(window.getStartTime(), window.getEndTime(), window.isEndsNextDay()))
                        .collect(ArrayList::new, ArrayList::add, ArrayList::addAll));
                case ADD -> windowsByDate.computeIfAbsent(override.getLocalDate(), ignored -> new ArrayList<>())
                        .addAll(override.getWindows().stream()
                                .map(window -> new LocalWindow(window.getStartTime(), window.getEndTime(), window.isEndsNextDay()))
                                .toList());
            }
        }

        var generated = windowsByDate.entrySet().stream()
                .flatMap(entry -> entry.getValue().stream()
                        .map(window -> toGeneratedWindow(doctor, zone, entry.getKey(), window)))
                .filter(window -> window.endsAt().isAfter(window.startsAt()))
                .sorted(Comparator.comparing(GeneratedWindow::startsAt).thenComparing(GeneratedWindow::endsAt))
                .toList();

        return merge(generated);
    }

    private void ensureExistingBookingsRemainAvailable(Long doctorId, LocalDate fromDate, LocalDate toDate,
                                                       List<GeneratedWindow> windows) {
        var bookings = appointmentRepository.findFutureBlockingAppointmentsForDoctor(
                doctorId,
                List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED),
                fromDate,
                toDate,
                OffsetDateTime.now()
        );
        if (bookings.isEmpty()) return;

        var firstStart = bookings.stream().map(Appointment::getStartsAt).min(OffsetDateTime::compareTo).orElseThrow();
        var lastEnd = bookings.stream().map(Appointment::getEndsAt).max(OffsetDateTime::compareTo).orElseThrow();
        // Regeneration only replaces rows whose localDate is in range. An overnight
        // window from the previous date can still cover a booking in this range.
        var preserved = availabilityWindowRepository.findPreservedOverlappingWindows(
                doctorId, fromDate, toDate, firstStart, lastEnd);
        for (var booking : bookings) {
            var stillAvailable = windows.stream().anyMatch(window ->
                    !window.startsAt().isAfter(booking.getStartsAt())
                            && !window.endsAt().isBefore(booking.getEndsAt()))
                    || preserved.stream().anyMatch(window ->
                    !window.getStartsAt().isAfter(booking.getStartsAt())
                            && !window.getEndsAt().isBefore(booking.getEndsAt()));
            if (!stillAvailable) {
                throw new BusinessValidationException(
                        "Schedule change would invalidate appointment " + booking.getId() + "."
                );
            }
        }
    }

    private Doctor getDoctorForUpdate(Long doctorId) {
        return doctorRepository.findByIdForUpdate(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found: " + doctorId));
    }

    private List<LocalDate> expandRule(DoctorScheduleRule rule, LocalDate fromDate, LocalDate toDate) {
        var effectiveFrom = max(fromDate, rule.getDtstartDate());
        var effectiveTo = rule.getUntilDate() == null ? toDate : dateTimeExtensions.min(toDate, rule.getUntilDate());
        if (effectiveTo.isBefore(effectiveFrom)) return List.of();

        if (rule.getRecurrenceType() == ScheduleRecurrenceType.DATES) return rule.getDates().stream()
                .map(DoctorScheduleRuleDate::getWorkDate)
                .filter(date -> !date.isBefore(effectiveFrom) && !date.isAfter(effectiveTo))
                .distinct()
                .sorted()
                .toList();

        var recur = new Recur<LocalDate>(rule.getRrule());
        return recur.getDates(rule.getDtstartDate(), effectiveFrom, effectiveTo.plusDays(1), -1).stream()
                .filter(date -> !date.isBefore(effectiveFrom) && !date.isAfter(effectiveTo))
                .distinct()
                .sorted()
                .toList();
    }

    private GeneratedWindow toGeneratedWindow(Doctor doctor, ZoneId zone, LocalDate localDate, LocalWindow window) {
        var start = localDate.atTime(window.startTime()).atZone(zone).toOffsetDateTime();
        var endDate = window.endsNextDay() ? localDate.plusDays(1) : localDate;
        var end = endDate.atTime(window.endTime()).atZone(zone).toOffsetDateTime();
        return new GeneratedWindow(doctor.getId(), localDate, start, end);
    }

    private List<GeneratedWindow> merge(List<GeneratedWindow> windows) {
        var merged = new ArrayList<GeneratedWindow>();
        for (var window : windows) {
            if (merged.isEmpty()) {
                merged.add(window);
                continue;
            }

            var previous = merged.getLast();
            if (!window.startsAt().isAfter(previous.endsAt()))
                merged.set(merged.size() - 1, new GeneratedWindow(
                    previous.doctorId(),
                    previous.localDate(),
                    previous.startsAt(),
                    dateTimeExtensions.max(previous.endsAt(), window.endsAt())
            ));
            else merged.add(window);
        }
        return merged;
    }

    private LocalDate max(LocalDate first, LocalDate second) {
        return first.isAfter(second) ? first : second;
    }

    private LocalDate min(LocalDate first, LocalDate second) {
        return first.isBefore(second) ? first : second;
    }



    private record LocalWindow(
            LocalTime startTime,
            LocalTime endTime,
            boolean endsNextDay
    ) {
    }

    private record GeneratedWindow(
            Long doctorId,
            LocalDate localDate,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt
    ) {
    }
}
