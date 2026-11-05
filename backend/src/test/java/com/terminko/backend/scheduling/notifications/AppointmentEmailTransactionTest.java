package com.terminko.backend.scheduling.notifications;

import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.AppointmentCreateRequest;
import com.terminko.backend.scheduling.dtos.ScheduleOverrideRequest;
import com.terminko.backend.scheduling.dtos.TimeWindowRequest;
import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.entity.ScheduleOverrideMode;
import com.terminko.backend.scheduling.services.AppointmentService;
import com.terminko.backend.scheduling.services.ScheduleOverrideService;
import com.terminko.backend.specializations.SpecializationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

@SpringBootTest(properties = {
        "terminko.email.enabled=true",
        "terminko.email.from=termini@example.com",
        "terminko.email.initial-delay-ms=3600000",
        "spring.mail.host=smtp.example.com"
})
@AutoConfigureMockMvc
class AppointmentEmailTransactionTest {
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired ApplicationEventPublisher events;
    @Autowired JdbcTemplate jdbc;
    @Autowired AppointmentEmailOutboxWorker worker;
    @MockitoBean JavaMailSender mail;
    @Autowired MockMvc mvc;
    @Autowired DoctorRepository doctors;
    @Autowired SpecializationRepository specializations;
    @Autowired ScheduleOverrideService overrides;
    @Autowired AppointmentService appointments;

    @Test
    void recordsOnlyCommittedEventsAndRetriesSmtpFailure() {
        var recipient = "outbox-" + UUID.randomUUID() + "@example.com";
        var event = new AppointmentEmailEvent(
                AppointmentEmailEvent.Type.CONFIRMED,
                recipient, "Ana", "Dr. Iva Novak",
                OffsetDateTime.parse("2026-11-10T09:00:00+01:00"), "Europe/Zagreb"
        );
        var transaction = new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {
            events.publishEvent(event);
            assertThat(statusFor(recipient)).isNull();
            verifyNoInteractions(mail);
        });
        assertThat(statusFor(recipient)).isEqualTo("PENDING");
        verifyNoInteractions(mail);

        transaction.executeWithoutResult(status -> {
            events.publishEvent(event);
            status.setRollbackOnly();
        });
        assertThat(countFor(recipient)).isEqualTo(1);

        doThrow(new MailSendException("SMTP unavailable"))
                .doNothing().when(mail).send(any(SimpleMailMessage.class));
        worker.runOnce();
        assertThat(statusFor(recipient)).isEqualTo("RETRY");
        assertThat(attemptsFor(recipient)).isEqualTo(1);
        assertThat(jdbc.queryForObject("""
                SELECT next_attempt_at > now() FROM terminko.appointment_email_outbox
                WHERE recipient_email = ?
                """, Boolean.class, recipient)).isTrue();

        jdbc.update("""
                UPDATE terminko.appointment_email_outbox SET next_attempt_at = now() - interval '1 second'
                WHERE recipient_email = ?
                """, recipient);
        worker.runOnce();
        assertThat(statusFor(recipient)).isEqualTo("SENT");
        assertThat(attemptsFor(recipient)).isEqualTo(2);
        worker.runOnce();
        verify(mail, times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void stopsRetryingAfterEightAttempts() {
        var recipient = "exhausted-" + UUID.randomUUID() + "@example.com";
        var event = new AppointmentEmailEvent(
                AppointmentEmailEvent.Type.CANCELLED,
                recipient, "Ana", "Dr. Iva Novak",
                OffsetDateTime.parse("2026-11-10T09:00:00+01:00"), "Europe/Zagreb"
        );
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> events.publishEvent(event));
        jdbc.update("""
                UPDATE terminko.appointment_email_outbox SET attempt_count = 7
                WHERE recipient_email = ?
                """, recipient);
        doThrow(new MailSendException("SMTP unavailable"))
                .when(mail).send(any(SimpleMailMessage.class));

        worker.runOnce();
        assertThat(statusFor(recipient)).isEqualTo("FAILED");
        assertThat(attemptsFor(recipient)).isEqualTo(8);
        assertThat(jdbc.queryForObject("""
                SELECT next_attempt_at FROM terminko.appointment_email_outbox
                WHERE recipient_email = ?
                """, OffsetDateTime.class, recipient)).isNull();
        worker.runOnce();
        verify(mail, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void parallelWorkersDoNotClaimTheSameEmail() throws Exception {
        var recipient = "parallel-" + UUID.randomUUID() + "@example.com";
        var event = new AppointmentEmailEvent(
                AppointmentEmailEvent.Type.RESCHEDULED,
                recipient, "Ana", "Dr. Iva Novak",
                OffsetDateTime.parse("2026-11-10T09:00:00+01:00"), "Europe/Zagreb"
        );
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> events.publishEvent(event));
        var sendStarted = new CountDownLatch(1);
        var releaseSend = new CountDownLatch(1);
        doAnswer(invocation -> {
            sendStarted.countDown();
            if (!releaseSend.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Send timed out");
            return null;
        }).when(mail).send(any(SimpleMailMessage.class));
        var executor = Executors.newSingleThreadExecutor();
        try {
            var firstRun = executor.submit(worker::runOnce);
            assertThat(sendStarted.await(5, TimeUnit.SECONDS)).isTrue();
            worker.runOnce();
            verify(mail, times(1)).send(any(SimpleMailMessage.class));
            releaseSend.countDown();
            firstRun.get(5, TimeUnit.SECONDS);
            assertThat(statusFor(recipient)).isEqualTo("SENT");
        } finally {
            releaseSend.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void adminCanReadPersistedDeliveryStatusForAppointment() throws Exception {
        var doctor = doctors.saveAndFlush(new Doctor(
                "Dr. Email Outbox", "Zagreb", null, null,
                Set.of(specializations.findAll().getFirst()), 30, "Europe/Zagreb"
        ));
        var date = LocalDate.now(ZoneId.of("Europe/Zagreb")).plusDays(2);
        overrides.putOverride(doctor.getId(), date, new ScheduleOverrideRequest(
                ScheduleOverrideMode.REPLACE, null,
                List.of(new TimeWindowRequest(LocalTime.of(9, 0), LocalTime.of(10, 0), false))
        ));
        var startsAt = date.atTime(9, 0).atZone(ZoneId.of("Europe/Zagreb")).toOffsetDateTime();
        var recipient = "endpoint-" + UUID.randomUUID() + "@example.com";
        var appointment = appointments.createAppointment(new AppointmentCreateRequest(
                doctor.getId(), startsAt, 30, "Ana", "+385911234567", null, null,
                AppointmentSource.ADMIN, AppointmentStatus.CONFIRMED, null, recipient
        ));

        mvc.perform(get("/api/appointments/{id}/email-notifications", appointment.id())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].recipientEmail").value(recipient))
                .andExpect(jsonPath("$[0].type").value("CONFIRMED"))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].attemptCount").value(0));
        verifyNoInteractions(mail);
        jdbc.update("DELETE FROM terminko.appointment_email_outbox WHERE appointment_id = ?", appointment.id());
    }

    private String statusFor(String recipient) {
        return jdbc.query("""
                SELECT status FROM terminko.appointment_email_outbox WHERE recipient_email = ?
                """, rs -> rs.next() ? rs.getString(1) : null, recipient);
    }

    private int countFor(String recipient) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM terminko.appointment_email_outbox WHERE recipient_email = ?
                """, Integer.class, recipient);
    }

    private int attemptsFor(String recipient) {
        return jdbc.queryForObject("""
                SELECT attempt_count FROM terminko.appointment_email_outbox WHERE recipient_email = ?
                """, Integer.class, recipient);
    }
}
