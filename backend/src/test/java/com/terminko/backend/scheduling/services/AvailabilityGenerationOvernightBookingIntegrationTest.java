package com.terminko.backend.scheduling.services;

import com.terminko.backend.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.entity.DoctorAvailabilityWindow;
import com.terminko.backend.scheduling.entity.DoctorScheduleRule;
import com.terminko.backend.scheduling.entity.ScheduleRecurrenceType;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleRuleRepository;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.specializations.SpecializationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(PostgresTestConfiguration.class)
@SpringBootTest
@Transactional
class AvailabilityGenerationOvernightBookingIntegrationTest {
    private static final ZoneId ZONE = ZoneId.of("Europe/Zagreb");

    @Autowired AvailabilityGenerationService generation;
    @Autowired DoctorRepository doctors;
    @Autowired SpecializationRepository specializations;
    @Autowired DoctorAvailabilityWindowRepository windows;
    @Autowired DoctorScheduleRuleRepository rules;
    @Autowired AppointmentRepository appointments;

    @Test
    void preservesBookingInPreviousDaysOvernightWindowWhileReplacingTodaysWindows() {
        var doctor = doctor();
        var date = LocalDate.now(ZONE).plusDays(2);
        var overnightStart = date.minusDays(1).atTime(22, 0).atZone(ZONE).toOffsetDateTime();
        var overnightEnd = date.atTime(6, 0).atZone(ZONE).toOffsetDateTime();
        var existing = windows.saveAndFlush(new DoctorAvailabilityWindow(
                doctor, date.minusDays(1), overnightStart, overnightEnd));
        var overnightRule = new DoctorScheduleRule(doctor, null, "Overnight", ScheduleRecurrenceType.DATES,
                date.minusDays(1), null, null, LocalTime.of(22, 0), LocalTime.of(6, 0), true);
        overnightRule.replaceDates(List.of(date.minusDays(1)));
        rules.saveAndFlush(overnightRule);
        var staleStart = date.atTime(10, 0).atZone(ZONE).toOffsetDateTime();
        var replaced = windows.saveAndFlush(new DoctorAvailabilityWindow(
                doctor, date, staleStart, staleStart.plusHours(2)));
        var bookingStart = date.atTime(2, 0).atZone(ZONE).toOffsetDateTime();
        appointments.saveAndFlush(new Appointment(doctor, null, "Overnight patient", null, null,
                AppointmentSource.ADMIN, AppointmentStatus.CONFIRMED, bookingStart,
                bookingStart.plusMinutes(30), date, null));

        assertDoesNotThrow(() -> generation.regenerateDoctor(doctor.getId(), date, date));

        assertFalse(windows.existsById(existing.getId()));
        assertTrue(windows.containsAppointmentRange(doctor.getId(), bookingStart, bookingStart.plusMinutes(30)));
        assertFalse(windows.existsById(replaced.getId()));
    }

    @Test
    void stillRejectsRemovalOfTheWindowThatActuallyContainsABooking() {
        var doctor = doctor();
        var date = LocalDate.now(ZONE).plusDays(2);
        var start = date.atTime(10, 0).atZone(ZONE).toOffsetDateTime();
        windows.saveAndFlush(new DoctorAvailabilityWindow(doctor, date, start.minusHours(1), start.plusHours(1)));
        appointments.saveAndFlush(new Appointment(doctor, null, "Daytime patient", null, null,
                AppointmentSource.ADMIN, AppointmentStatus.CONFIRMED, start,
                start.plusMinutes(30), date, null));

        assertThrows(BusinessValidationException.class,
                () -> generation.regenerateDoctor(doctor.getId(), date, date));
    }

    private Doctor doctor() {
        return doctors.saveAndFlush(new Doctor("Dr. Overnight Test", "Zagreb", null, null,
                Set.of(specializations.findAll().getFirst()), 30, ZONE.getId()));
    }
}
