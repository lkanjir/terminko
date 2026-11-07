package com.terminko.backend.scheduling.services;

import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.AppointmentCreateRequest;
import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.scheduling.repos.DoctorAvailabilityWindowRepository;
import com.terminko.backend.shared.exception.BusinessValidationException;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionOperations;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AppointmentInitialStatusTest {
    @Test
    void rejectsTerminalStatusBeforeAnyDatabaseWrite() {
        var transactions = mock(TransactionOperations.class);
        var service = new AppointmentService(
                mock(AppointmentRepository.class), mock(DoctorRepository.class),
                mock(CallRepository.class), mock(DoctorAvailabilityWindowRepository.class),
                mock(SchedulingMapper.class), transactions
        );

        for (var status : List.of(AppointmentStatus.CANCELLED, AppointmentStatus.COMPLETED,
                AppointmentStatus.NO_SHOW)) {
            var request = new AppointmentCreateRequest(
                    7L, OffsetDateTime.now().plusDays(1), 30, null, null,
                    null, null, AppointmentSource.ADMIN, status, null
            );
            assertThrows(BusinessValidationException.class,
                    () -> service.createAppointment(request, AppointmentSource.ADMIN));
        }
        verifyNoInteractions(transactions);
    }
}
