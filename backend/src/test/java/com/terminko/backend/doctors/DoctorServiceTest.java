package com.terminko.backend.doctors;

import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.scheduling.repos.DoctorScheduleOverrideRepository;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.services.AvailabilityGenerationService;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.specializations.Specialization;
import com.terminko.backend.specializations.SpecializationRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class DoctorServiceTest {
    @Test
    void deactivationAndReactivationChangeAvailabilityOnlyWhenStatusChanges() {
        var doctors = mock(DoctorRepository.class);
        var generation = mock(AvailabilityGenerationService.class);
        var appointments = mock(AppointmentRepository.class);
        var service = new DoctorService(
                doctors,
                mock(SpecializationRepository.class),
                generation,
                mock(DoctorAvailabilityWindowRepository.class),
                mock(DoctorScheduleOverrideRepository.class),
                appointments
        );
        var doctor = new Doctor(
                "Dr. Ana Horvat", "Zagreb", null, null,
                Set.of(new Specialization("Kardiologija", null)), 30, "Europe/Zagreb"
        );
        when(doctors.findByIdForUpdate(7L)).thenReturn(Optional.of(doctor));

        assertFalse(service.updateActive(7L, false).isActive());
        assertFalse(service.updateActive(7L, false).isActive());
        verify(doctors, times(1)).saveAndFlush(doctor);
        verifyNoInteractions(generation);

        assertTrue(service.updateActive(7L, true).isActive());
        verify(doctors, times(2)).saveAndFlush(doctor);
        verify(generation).regenerateDefaultHorizon(7L);
    }

    @Test
    void refusesDeactivationWhileFutureAppointmentsAreBooked() {
        var doctors = mock(DoctorRepository.class);
        var appointments = mock(AppointmentRepository.class);
        var generation = mock(AvailabilityGenerationService.class);
        var service = new DoctorService(
                doctors,
                mock(SpecializationRepository.class),
                generation,
                mock(DoctorAvailabilityWindowRepository.class),
                mock(DoctorScheduleOverrideRepository.class),
                appointments
        );
        var doctor = new Doctor(
                "Dr. Ana Horvat", "Zagreb", null, null,
                Set.of(new Specialization("Kardiologija", null)), 30, "Europe/Zagreb"
        );
        when(doctors.findByIdForUpdate(7L)).thenReturn(Optional.of(doctor));
        when(appointments.hasFutureBlockingAppointment(eq(7L), anyCollection(), any())).thenReturn(true);

        assertThrows(BusinessValidationException.class, () -> service.updateActive(7L, false));
        assertTrue(doctor.isActive());
        verify(doctors, never()).saveAndFlush(any());
        verifyNoInteractions(generation);
    }
}
