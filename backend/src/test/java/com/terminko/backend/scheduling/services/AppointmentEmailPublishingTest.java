package com.terminko.backend.scheduling.services;

import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.AppointmentCreateRequest;
import com.terminko.backend.scheduling.dtos.AppointmentRescheduleRequest;
import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.notifications.AppointmentEmailEvent;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.specializations.Specialization;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionOperations;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class AppointmentEmailPublishingTest {
    @Test
    void sendsCreationAndRescheduleEventsForConfirmedAppointment() {
        var appointments = mock(AppointmentRepository.class);
        var doctors = mock(DoctorRepository.class);
        var windows = mock(DoctorAvailabilityWindowRepository.class);
        var publisher = mock(ApplicationEventPublisher.class);
        var transactions = mock(TransactionOperations.class);
        when(transactions.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });
        var doctor = new Doctor("Dr. Iva Novak", "Zagreb", null, null,
                Set.of(new Specialization("Kardiologija", null)), 30, "Europe/Zagreb");
        ReflectionTestUtils.setField(doctor, "id", 7L);
        when(doctors.findByIdForUpdate(7L)).thenReturn(Optional.of(doctor));
        when(windows.containsAppointmentRange(anyLong(), any(), any())).thenReturn(true);
        when(appointments.saveAndFlush(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var service = new AppointmentService(appointments, doctors, mock(CallRepository.class), windows,
                mock(SchedulingMapper.class), transactions, publisher);
        var start = OffsetDateTime.parse("2026-11-10T09:00:00+01:00");

        service.createAppointment(new AppointmentCreateRequest(7L, start, 30, "Ana Horvat", null,
                null, null, null, null, null, "ana@example.com"));

        var created = org.mockito.ArgumentCaptor.forClass(Appointment.class);
        verify(appointments).saveAndFlush(created.capture());
        ReflectionTestUtils.setField(created.getValue(), "id", 42L);
        when(appointments.findByIdForUpdate(42L)).thenReturn(Optional.of(created.getValue()));
        service.rescheduleAppointment(42L, new AppointmentRescheduleRequest(7L, start.plusHours(1), null));

        var events = org.mockito.ArgumentCaptor.forClass(AppointmentEmailEvent.class);
        verify(publisher, times(2)).publishEvent(events.capture());
        assertEquals(AppointmentEmailEvent.Type.CONFIRMED, events.getAllValues().get(0).type());
        assertEquals(AppointmentEmailEvent.Type.RESCHEDULED, events.getAllValues().get(1).type());
        assertEquals(start.plusHours(1), events.getAllValues().get(1).startsAt());
    }

    @Test
    void publishesConfirmationAndCancellationOnlyOnRealStatusChanges() {
        var appointments = mock(AppointmentRepository.class);
        var publisher = mock(ApplicationEventPublisher.class);
        var doctor = new Doctor("Dr. Iva Novak", "Zagreb", null, null,
                Set.of(new Specialization("Kardiologija", null)), 30, "Europe/Zagreb");
        var start = OffsetDateTime.parse("2026-11-10T09:00:00+01:00");
        var appointment = new Appointment(doctor, null, "Ana Horvat", null, null,
                AppointmentSource.ADMIN, AppointmentStatus.PENDING,
                start, start.plusMinutes(30), start.toLocalDate(), null, "ana@example.com");
        when(appointments.findByIdForUpdate(7L)).thenReturn(Optional.of(appointment));
        var service = new AppointmentService(
                appointments, mock(DoctorRepository.class), mock(CallRepository.class),
                mock(DoctorAvailabilityWindowRepository.class), mock(SchedulingMapper.class),
                mock(TransactionOperations.class), publisher
        );

        service.updateStatus(7L, AppointmentStatus.CONFIRMED);
        service.updateStatus(7L, AppointmentStatus.CONFIRMED);
        service.updateStatus(7L, AppointmentStatus.CANCELLED);

        var events = org.mockito.ArgumentCaptor.forClass(AppointmentEmailEvent.class);
        verify(publisher, times(2)).publishEvent(events.capture());
        assertEquals(AppointmentEmailEvent.Type.CONFIRMED, events.getAllValues().get(0).type());
        assertEquals(AppointmentEmailEvent.Type.CANCELLED, events.getAllValues().get(1).type());
        assertEquals("ana@example.com", events.getAllValues().get(0).patientEmail());
    }
}
