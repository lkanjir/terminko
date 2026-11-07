package com.terminko.backend.doctors;

import com.terminko.backend.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.specializations.SpecializationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(PostgresTestConfiguration.class)
@SpringBootTest
@Transactional
class DoctorDeactivationIntegrationTest {
    @Autowired DoctorService doctorService;
    @Autowired DoctorRepository doctorRepository;
    @Autowired SpecializationRepository specializationRepository;
    @Autowired AppointmentRepository appointmentRepository;

    @Test
    void confirmedFutureBookingBlocksDeactivationUntilCancelled() {
        var doctor = doctorRepository.saveAndFlush(new Doctor(
                "Dr. Deactivation Test", "Zagreb", null, null,
                Set.of(specializationRepository.findAll().getFirst()), 30, "Europe/Zagreb"
        ));
        var date = LocalDate.now(ZoneId.of("Europe/Zagreb")).plusDays(2);
        var start = date.atTime(9, 0).atZone(ZoneId.of("Europe/Zagreb")).toOffsetDateTime();
        var booking = appointmentRepository.saveAndFlush(new Appointment(
                doctor, null, "Pacijent", null, null, AppointmentSource.ADMIN,
                AppointmentStatus.CONFIRMED, start, start.plusMinutes(30), date, null
        ));

        assertThrows(BusinessValidationException.class,
                () -> doctorService.updateActive(doctor.getId(), false));
        assertTrue(doctorRepository.findById(doctor.getId()).orElseThrow().isActive());

        booking.updateStatus(AppointmentStatus.CANCELLED);
        appointmentRepository.saveAndFlush(booking);
        assertFalse(doctorService.updateActive(doctor.getId(), false).isActive());
    }
}
