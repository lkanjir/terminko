package com.terminko.backend.scheduling.services;

import com.terminko.backend.PostgresTestConfiguration;
import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.entity.*;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleOverrideRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleRuleRepository;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.specializations.SpecializationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@Import(PostgresTestConfiguration.class)
@SpringBootTest
@Transactional
class AvailabilityGenerationBoundaryIntegrationTest {
    private static final ZoneId ZONE = ZoneId.of("Europe/Zagreb");

    @Autowired AvailabilityGenerationService generation;
    @Autowired DoctorRepository doctors;
    @Autowired SpecializationRepository specializations;
    @Autowired DoctorScheduleRuleRepository rules;
    @Autowired DoctorScheduleOverrideRepository overrides;
    @Autowired DoctorAvailabilityWindowRepository windows;
    @Autowired AppointmentRepository appointments;

    @Test
    void firstDefaultHorizonRefreshIncludesYesterdayOvernightShift() {
        var doctor = doctor();
        var today = LocalDate.now(ZONE);
        rule(doctor, today.minusDays(1), "Previous night", 22, 0, 6, 0, true);

        generation.regenerateDefaultHorizon(doctor.getId());
        generation.regenerateDefaultHorizon(doctor.getId());

        assertCovered(doctor, at(today, 2, 0), true);
        assertEquals(1, windows.findByDoctorId(doctor.getId()).size());
    }

    @Test
    void closingSecondDateOfAdjacentShiftsRemovesOnlyItsPartAndStaysStableOnRefresh() {
        var doctor = doctor();
        var day = futureDay();
        rule(doctor, day, "Night", 22, 0, 6, 0, true);
        rule(doctor, day.plusDays(1), "Morning", 6, 0, 14, 0, false);
        generation.regenerateDoctor(doctor.getId(), day, day.plusDays(1));
        assertEquals(1, windows.findByDoctorId(doctor.getId()).size());
        assertCovered(doctor, at(day.plusDays(1), 13, 30), true);

        close(doctor, day.plusDays(1));
        generation.regenerateDoctor(doctor.getId(), day.plusDays(1), day.plusDays(1));
        assertEquals(1, windows.findByDoctorId(doctor.getId()).size());
        assertCovered(doctor, at(day.plusDays(1), 5, 30), true);
        assertCovered(doctor, at(day.plusDays(1), 6, 0), false);

        generation.regenerateDoctor(doctor.getId(), day, day.plusDays(1));
        generation.regenerateDoctor(doctor.getId(), day.plusDays(1), day.plusDays(1));
        assertEquals(1, windows.findByDoctorId(doctor.getId()).size());
        assertCovered(doctor, at(day.plusDays(1), 5, 30), true);
        assertCovered(doctor, at(day.plusDays(1), 6, 0), false);
    }

    @Test
    void closingSecondDateOfOverlappingShiftsDoesNotLeaveItsTail() {
        var doctor = doctor();
        var day = futureDay();
        rule(doctor, day, "Night", 22, 0, 6, 0, true);
        rule(doctor, day.plusDays(1), "Overlap", 5, 0, 14, 0, false);
        generation.regenerateDoctor(doctor.getId(), day, day.plusDays(1));
        assertEquals(1, windows.findByDoctorId(doctor.getId()).size());

        close(doctor, day.plusDays(1));
        generation.regenerateDoctor(doctor.getId(), day.plusDays(1), day.plusDays(1));
        assertEquals(1, windows.findByDoctorId(doctor.getId()).size());
        assertCovered(doctor, at(day.plusDays(1), 5, 30), true);
        assertCovered(doctor, at(day.plusDays(1), 6, 0), false);
    }

    @Test
    void partialClosureSplitsMultiDayChainAndKeepsBookingAcrossMidnight() {
        var doctor = doctor();
        var day = futureDay();
        rule(doctor, day, "First night", 22, 0, 6, 0, true);
        rule(doctor, day.plusDays(1), "Second night", 6, 0, 6, 0, true);
        rule(doctor, day.plusDays(2), "Last morning", 6, 0, 14, 0, false);
        generation.regenerateDoctor(doctor.getId(), day, day.plusDays(2));
        assertEquals(1, windows.findByDoctorId(doctor.getId()).size());
        var bookingStart = at(day, 23, 30);
        book(doctor, bookingStart, bookingStart.plusHours(1), day);

        close(doctor, day.plusDays(1));
        assertDoesNotThrow(() -> generation.regenerateDoctor(doctor.getId(), day.plusDays(1), day.plusDays(1)));
        assertEquals(2, windows.findByDoctorId(doctor.getId()).size());
        assertTrue(windows.containsAppointmentRange(doctor.getId(), bookingStart, bookingStart.plusHours(1)));
        assertCovered(doctor, at(day.plusDays(1), 12, 0), false);
        assertCovered(doctor, at(day.plusDays(2), 7, 0), true);
    }

    @Test
    void partialClosureStillRejectsBookingThatDependsOnClosedSourceDate() {
        var doctor = doctor();
        var day = futureDay();
        rule(doctor, day, "Night", 22, 0, 6, 0, true);
        rule(doctor, day.plusDays(1), "Morning", 6, 0, 14, 0, false);
        generation.regenerateDoctor(doctor.getId(), day, day.plusDays(1));
        var bookingStart = at(day.plusDays(1), 7, 0);
        book(doctor, bookingStart, bookingStart.plusMinutes(30), day.plusDays(1));

        close(doctor, day.plusDays(1));
        assertThrows(BusinessValidationException.class,
                () -> generation.regenerateDoctor(doctor.getId(), day.plusDays(1), day.plusDays(1)));
    }

    private Doctor doctor() {
        return doctors.saveAndFlush(new Doctor("Dr. Boundary Test", "Zagreb", null, null,
                Set.of(specializations.findAll().getFirst()), 30, ZONE.getId()));
    }

    private LocalDate futureDay() {
        return LocalDate.now(ZONE).plusDays(3);
    }

    private OffsetDateTime at(LocalDate date, int hour, int minute) {
        return date.atTime(hour, minute).atZone(ZONE).toOffsetDateTime();
    }

    private void rule(Doctor doctor, LocalDate date, String name,
                      int startHour, int startMinute, int endHour, int endMinute, boolean endsNextDay) {
        var rule = new DoctorScheduleRule(doctor, null, name, ScheduleRecurrenceType.DATES,
                date, null, null, LocalTime.of(startHour, startMinute),
                LocalTime.of(endHour, endMinute), endsNextDay);
        rule.replaceDates(List.of(date));
        rules.saveAndFlush(rule);
    }

    private void close(Doctor doctor, LocalDate date) {
        overrides.saveAndFlush(new DoctorScheduleOverride(doctor, date, ScheduleOverrideMode.CLOSED, "Closed"));
    }

    private void book(Doctor doctor, OffsetDateTime start, OffsetDateTime end, LocalDate localDate) {
        appointments.saveAndFlush(new Appointment(doctor, null, "Patient", null, null,
                AppointmentSource.ADMIN, AppointmentStatus.CONFIRMED, start, end, localDate, null));
    }

    private void assertCovered(Doctor doctor, OffsetDateTime start, boolean expected) {
        assertEquals(expected, windows.containsAppointmentRange(
                doctor.getId(), start, start.plusMinutes(30)));
    }
}
