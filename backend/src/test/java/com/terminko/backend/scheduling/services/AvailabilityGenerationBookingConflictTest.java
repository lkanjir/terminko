package com.terminko.backend.scheduling.services;

import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleOverrideRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleRuleRepository;
import com.terminko.backend.shared.DateTimeExtensions;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.specializations.Specialization;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AvailabilityGenerationBookingConflictTest {
    @Test
    void refusesToRemoveAvailabilityContainingFutureConfirmedBooking() {
        var doctors = mock(DoctorRepository.class);
        var rules = mock(DoctorScheduleRuleRepository.class);
        var overrides = mock(DoctorScheduleOverrideRepository.class);
        var windows = mock(DoctorAvailabilityWindowRepository.class);
        var appointments = mock(AppointmentRepository.class);
        var doctor = new Doctor("Dr. Ana Horvat", "Zagreb", null, null,
                Set.of(new Specialization("Kardiologija", null)), 30, "Europe/Zagreb");
        var date = LocalDate.now(ZoneId.of("Europe/Zagreb")).plusDays(2);
        var start = date.atTime(9, 0).atZone(ZoneId.of("Europe/Zagreb")).toOffsetDateTime();
        var booking = new Appointment(doctor, null, "Pacijent", null, null,
                AppointmentSource.ADMIN, AppointmentStatus.CONFIRMED,
                start, start.plusMinutes(30), date, null);
        when(doctors.findByIdForUpdate(7L)).thenReturn(Optional.of(doctor));
        when(appointments.findFutureBlockingAppointmentsForDoctor(eq(7L), anyCollection(), eq(date), eq(date), any()))
                .thenReturn(List.of(booking));
        var service = new AvailabilityGenerationService(doctors, rules, overrides, windows, appointments,
                mock(DateTimeExtensions.class));

        assertThrows(BusinessValidationException.class, () -> service.regenerateDoctor(7L, date, date));
        verify(windows, never()).deleteForDoctorAndDateRange(anyLong(), any(), any());
        verify(windows, never()).saveAll(any());
    }
}
