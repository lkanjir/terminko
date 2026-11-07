package com.terminko.backend.scheduling.services;

import com.terminko.backend.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.AppointmentCreateRequest;
import com.terminko.backend.scheduling.dtos.AppointmentDetailsUpdateRequest;
import com.terminko.backend.scheduling.dtos.AppointmentRescheduleRequest;
import com.terminko.backend.scheduling.dtos.ScheduleOverrideRequest;
import com.terminko.backend.scheduling.dtos.TimeWindowRequest;
import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.entity.ScheduleOverrideMode;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Import(PostgresTestConfiguration.class)
@SpringBootTest
@Transactional
class AppointmentIdempotencyIntegrationTest {
    @Autowired DoctorRepository doctors;
    @Autowired SpecializationRepository specializations;
    @Autowired ScheduleOverrideService overrides;
    @Autowired AppointmentService appointments;

    @Test
    void originalCreateRequestStillReplaysAfterRescheduleAndDetailsEdit() {
        var doctor = doctors.saveAndFlush(new Doctor(
                "Dr. Idempotency Integration", "Zagreb", null, null,
                Set.of(specializations.findAll().getFirst()), 30, "Europe/Zagreb"
        ));
        var date = LocalDate.now(ZoneId.of("Europe/Zagreb")).plusDays(2);
        overrides.putOverride(doctor.getId(), date, new ScheduleOverrideRequest(
                ScheduleOverrideMode.REPLACE, null,
                List.of(new TimeWindowRequest(LocalTime.of(9, 0), LocalTime.of(11, 0), false))
        ));
        var start = date.atTime(9, 0).atZone(ZoneId.of("Europe/Zagreb")).toOffsetDateTime();
        var original = new AppointmentCreateRequest(
                doctor.getId(), start, 30, "Prvi pacijent", "+385911234567", "Kontrola", null,
                AppointmentSource.ADMIN, AppointmentStatus.CONFIRMED, "idempotency-integration-key",
                "prvi@example.com"
        );

        var created = appointments.createAppointment(original);
        appointments.rescheduleAppointment(created.id(),
                new AppointmentRescheduleRequest(doctor.getId(), start.plusMinutes(30), null));
        appointments.updateDetails(created.id(),
                new AppointmentDetailsUpdateRequest("Izmijenjen pacijent", null, "prvi@example.com", "Nova uputnica"));

        var replay = appointments.createAppointment(original);
        assertEquals(created.id(), replay.id());
        assertEquals(start.plusMinutes(30), replay.startsAt());
        assertEquals("Izmijenjen pacijent", replay.patientName());
        assertEquals("prvi@example.com", replay.patientEmail());
        assertThrows(ResourceAlreadyExistsException.class,
                () -> appointments.createAppointment(new AppointmentCreateRequest(
                        doctor.getId(), start, 30, "Prvi pacijent", "+385911234567", "Kontrola", null,
                        AppointmentSource.ADMIN, AppointmentStatus.CONFIRMED, "idempotency-integration-key",
                        "drugi@example.com"
                )));
    }
}
