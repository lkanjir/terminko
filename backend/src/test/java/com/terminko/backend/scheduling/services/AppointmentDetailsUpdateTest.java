package com.terminko.backend.scheduling.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.AppointmentDetailsUpdateRequest;
import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.notifications.AppointmentEmailEvent;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import com.terminko.backend.specializations.Specialization;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionOperations;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AppointmentDetailsUpdateTest {
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final DoctorRepository doctors = mock(DoctorRepository.class);
    private final DoctorAvailabilityWindowRepository windows = mock(DoctorAvailabilityWindowRepository.class);
    private final SchedulingMapper mapper = mock(SchedulingMapper.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final AppointmentService service = new AppointmentService(
            appointments, doctors, mock(CallRepository.class), windows, mapper, mock(TransactionOperations.class), events);
    private Appointment appointment;

    @BeforeEach
    void setUp() {
        var doctor = new Doctor("Dr. Ana Horvat", "Zagreb", null, null,
                Set.of(new Specialization("Kardiologija", null)), 30, "Europe/Zagreb");
        ReflectionTestUtils.setField(doctor, "id", 7L);
        var start = LocalDate.now().plusDays(2).atTime(LocalTime.of(9, 0))
                .atZone(ZoneId.of("Europe/Zagreb")).toOffsetDateTime();
        appointment = new Appointment(doctor, null, "Staro ime", "+385911234567", "Stari razlog",
                AppointmentSource.ADMIN, AppointmentStatus.CONFIRMED,
                start, start.plusMinutes(30), start.toLocalDate(), "original-key");
        ReflectionTestUtils.setField(appointment, "id", 42L);
        when(appointments.findByIdForUpdate(42L)).thenReturn(Optional.of(appointment));
        when(appointments.saveAndFlush(appointment)).thenReturn(appointment);
    }

    @Test
    void replacesAndNormalizesDetailsWithoutChangingBookingIdentityOrStatus() {
        var originalDoctor = appointment.getDoctor();
        var originalStart = appointment.getStartsAt();
        var originalEnd = appointment.getEndsAt();

        service.updateDetails(42L, new AppointmentDetailsUpdateRequest("  Novo ime  ", "   ", null, "  Kontrola  "));

        assertEquals("Novo ime", appointment.getPatientName());
        assertNull(appointment.getPatientPhone());
        assertEquals("Kontrola", appointment.getReason());
        assertSame(originalDoctor, appointment.getDoctor());
        assertEquals(originalStart, appointment.getStartsAt());
        assertEquals(originalEnd, appointment.getEndsAt());
        assertEquals(AppointmentStatus.CONFIRMED, appointment.getStatus());
        assertEquals(AppointmentSource.ADMIN, appointment.getSource());
        assertEquals("original-key", appointment.getIdempotencyKey());
        verify(appointments).saveAndFlush(appointment);
        verifyNoInteractions(doctors, windows);
        verifyNoInteractions(events);
    }

    @Test
    void newEmailOnConfirmedAppointmentReceivesConfirmationEvent() {
        service.updateDetails(42L, new AppointmentDetailsUpdateRequest(
                "Staro ime", "+385911234567", "  pacijent@example.com  ", "Stari razlog"));

        assertEquals("pacijent@example.com", appointment.getPatientEmail());
        verify(events).publishEvent(argThat((AppointmentEmailEvent event) ->
                event.type() == AppointmentEmailEvent.Type.CONFIRMED
                        && event.patientEmail().equals("pacijent@example.com")));
    }

    @Test
    void unchangedDetailsAreIdempotentAndDoNotWrite() {
        service.updateDetails(42L, new AppointmentDetailsUpdateRequest("Staro ime", "+385911234567", null, "Stari razlog"));
        verify(appointments, never()).saveAndFlush(appointment);
        verifyNoInteractions(events);
    }

    @Test
    void missingAppointmentReturnsNotFound() {
        when(appointments.findByIdForUpdate(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.updateDetails(99L, new AppointmentDetailsUpdateRequest(null, null, null, null)));
    }

    @Test
    void requestRequiresAllKeysButAllowsNullToClearAndLimitsLengths() throws Exception {
        var mapper = new ObjectMapper();
        assertThrows(com.fasterxml.jackson.databind.JsonMappingException.class,
                () -> mapper.readValue("{\"patientName\":\"Ana\",\"patientPhone\":null}", AppointmentDetailsUpdateRequest.class));
        var clear = mapper.readValue("{\"patientName\":null,\"patientPhone\":null,\"patientEmail\":null,\"reason\":null}",
                AppointmentDetailsUpdateRequest.class);
        assertNull(clear.patientName());

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var violations = factory.getValidator().validate(new AppointmentDetailsUpdateRequest("x".repeat(201), null, null, null));
            assertEquals(1, violations.size());
            assertEquals("patientName", violations.iterator().next().getPropertyPath().toString());
            var invalidEmail = factory.getValidator().validate(new AppointmentDetailsUpdateRequest(null, null, "not-an-email", null));
            assertEquals(1, invalidEmail.size());
            assertEquals("patientEmail", invalidEmail.iterator().next().getPropertyPath().toString());
        }
    }
}
