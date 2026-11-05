package com.terminko.backend.scheduling.services;

import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.AppointmentRescheduleRequest;
import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import com.terminko.backend.specializations.Specialization;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionOperations;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AppointmentReschedulingTest {
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final DoctorRepository doctors = mock(DoctorRepository.class);
    private final DoctorAvailabilityWindowRepository windows = mock(DoctorAvailabilityWindowRepository.class);
    private final SchedulingMapper mapper = mock(SchedulingMapper.class);
    private final TransactionOperations transactions = mock(TransactionOperations.class);
    private AppointmentService service;
    private Appointment appointment;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        when(transactions.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });
        doctor = new Doctor("Dr. Ana Horvat", "Zagreb", null, null,
                Set.of(new Specialization("Kardiologija", null)), 30, "Europe/Zagreb");
        ReflectionTestUtils.setField(doctor, "id", 7L);
        var oldStart = LocalDate.now().plusDays(2).atTime(LocalTime.of(9, 0))
                .atZone(ZoneId.of("Europe/Zagreb")).toOffsetDateTime();
        appointment = new Appointment(doctor, null, "Pacijent", null, null,
                AppointmentSource.ADMIN, AppointmentStatus.CONFIRMED,
                oldStart, oldStart.plusMinutes(30), oldStart.toLocalDate(), null);
        ReflectionTestUtils.setField(appointment, "id", 42L);
        when(appointments.findByIdForUpdate(42L)).thenReturn(Optional.of(appointment));
        when(doctors.findByIdForUpdate(7L)).thenReturn(Optional.of(doctor));
        service = new AppointmentService(appointments, doctors, mock(CallRepository.class), windows, mapper, transactions);
    }

    @Test
    void movesAppointmentAndPreservesDurationAndPatientData() {
        var newStart = appointment.getStartsAt().plusHours(1);
        when(windows.containsAppointmentRange(eq(7L), eq(newStart), eq(newStart.plusMinutes(30)))).thenReturn(true);
        when(appointments.saveAndFlush(appointment)).thenReturn(appointment);

        service.rescheduleAppointment(42L, new AppointmentRescheduleRequest(7L, newStart, null));

        assertEquals(newStart, appointment.getStartsAt());
        assertEquals(newStart.plusMinutes(30), appointment.getEndsAt());
        assertEquals("Pacijent", appointment.getPatientName());
        assertEquals(AppointmentStatus.CONFIRMED, appointment.getStatus());
        var lockOrder = inOrder(doctors, appointments);
        lockOrder.verify(doctors).findByIdForUpdate(7L);
        lockOrder.verify(appointments).findByIdForUpdate(42L);
        verify(appointments).saveAndFlush(appointment);
    }

    @Test
    void rejectsOverlappingAppointmentWithoutChangingExistingOne() {
        var oldStart = appointment.getStartsAt();
        var newStart = oldStart.plusHours(1);
        when(windows.containsAppointmentRange(anyLong(), any(), any())).thenReturn(true);
        when(appointments.hasBlockingOverlapExcluding(eq(42L), eq(7L), eq(List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED)), any(), any()))
                .thenReturn(true);

        assertThrows(ResourceAlreadyExistsException.class,
                () -> service.rescheduleAppointment(42L, new AppointmentRescheduleRequest(7L, newStart, null)));
        assertEquals(oldStart, appointment.getStartsAt());
        verify(appointments, never()).saveAndFlush(any());
    }

    @Test
    void rejectsReschedulingOfCompletedAppointment() {
        appointment.updateStatus(AppointmentStatus.COMPLETED);
        var requestedStart = appointment.getStartsAt().plusHours(1);

        assertThrows(BusinessValidationException.class,
                () -> service.rescheduleAppointment(42L, new AppointmentRescheduleRequest(7L, requestedStart, null)));
        verifyNoInteractions(windows);
    }
}
