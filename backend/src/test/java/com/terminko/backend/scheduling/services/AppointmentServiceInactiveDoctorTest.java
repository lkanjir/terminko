package com.terminko.backend.scheduling.services;

import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.AppointmentCreateRequest;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.specializations.Specialization;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionCallback;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AppointmentServiceInactiveDoctorTest {
    @Test
    void cannotBookAnInactiveDoctorEvenIfOldAvailabilityWindowsRemain() {
        var appointments = mock(AppointmentRepository.class);
        var doctors = mock(DoctorRepository.class);
        var windows = mock(DoctorAvailabilityWindowRepository.class);
        var transactions = mock(TransactionOperations.class);
        when(transactions.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });
        var doctor = new Doctor(
                "Dr. Ana Horvat", "Zagreb", null, null,
                Set.of(new Specialization("Kardiologija", null)), 30, "Europe/Zagreb"
        );
        doctor.setActive(false);
        when(doctors.findByIdForUpdate(7L)).thenReturn(Optional.of(doctor));
        var service = new AppointmentService(
                appointments, doctors, mock(CallRepository.class), windows,
                mock(SchedulingMapper.class), transactions
        );
        var request = new AppointmentCreateRequest(
                7L, OffsetDateTime.now().plusDays(1), null, "Pacijent", null,
                null, null, null, null, null
        );

        var error = assertThrows(BusinessValidationException.class, () -> service.createAppointment(request));
        assertEquals("Doctor is inactive.", error.getMessage());
        verifyNoInteractions(windows, appointments);
    }
}
