package com.terminko.backend.scheduling.notifications;

import com.terminko.backend.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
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
import org.junit.jupiter.api.AfterEach;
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
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

@Import(PostgresTestConfiguration.class)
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
    @Autowired AppointmentEmailSender sender;
    @MockitoBean JavaMailSender mail;
    @Autowired MockMvc mvc;
    @Autowired DoctorRepository doctors;
    @Autowired SpecializationRepository specializations;
    @Autowired ScheduleOverrideService overrides;
    @Autowired AppointmentService appointments;
    private final List<Long> fixtureAppointments = new ArrayList<>();
    private final List<Long> fixtureDoctors = new ArrayList<>();

    @AfterEach
    void removeFixtures() {
        for (var id : fixtureAppointments)
            jdbc.update("DELETE FROM terminko.appointment_email_outbox WHERE appointment_id = ?", id);
        for (var id : fixtureAppointments)
            jdbc.update("DELETE FROM terminko.appointments WHERE id = ?", id);
        for (var id : fixtureDoctors)
            jdbc.update("DELETE FROM terminko.doctors WHERE id = ?", id);
    }

    @Test
    void recordsOnlyCommittedEventsAndRetriesSmtpFailure() {
        var recipient = "outbox-" + UUID.randomUUID() + "@example.com";
        var event = event(AppointmentEmailEvent.Type.CONFIRMED, recipient);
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
        var event = event(AppointmentEmailEvent.Type.CANCELLED, recipient);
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
        var event = event(AppointmentEmailEvent.Type.RESCHEDULED, recipient);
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
    void expiredTrailingBatchClaimIsSentOnlyByItsNewOwner() throws Exception {
        var firstRecipient = "batch-first-" + UUID.randomUUID() + "@example.com";
        var secondRecipient = "batch-second-" + UUID.randomUUID() + "@example.com";
        var first = event(AppointmentEmailEvent.Type.CONFIRMED, firstRecipient);
        var second = event(AppointmentEmailEvent.Type.CONFIRMED, secondRecipient);
        var transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> {
            events.publishEvent(first);
            events.publishEvent(second);
        });

        var sendStarted = new CountDownLatch(1);
        var releaseFirstSend = new CountDownLatch(1);
        var firstSendRecipient = new AtomicReference<String>();
        var sendCount = new AtomicInteger();
        doAnswer(invocation -> {
            var message = invocation.getArgument(0, SimpleMailMessage.class);
            if (sendCount.incrementAndGet() == 1) {
                firstSendRecipient.set(message.getTo()[0]);
                sendStarted.countDown();
                if (!releaseFirstSend.await(5, TimeUnit.SECONDS))
                    throw new IllegalStateException("First SMTP send timed out");
            }
            return null;
        }).when(mail).send(any(SimpleMailMessage.class));

        var secondWorker = new AppointmentEmailOutboxWorker(jdbc, transactionManager, sender);
        var executor = Executors.newSingleThreadExecutor();
        try {
            var firstRun = executor.submit(worker::runOnce);
            assertThat(sendStarted.await(5, TimeUnit.SECONDS)).isTrue();
            var trailingRecipient = firstSendRecipient.get().equals(firstRecipient)
                    ? secondRecipient : firstRecipient;
            assertThat(statusFor(trailingRecipient)).isEqualTo("PROCESSING");
            jdbc.update("""
                    UPDATE terminko.appointment_email_outbox
                    SET leased_until = now() - interval '1 second'
                    WHERE recipient_email = ?
                    """, trailingRecipient);

            secondWorker.runOnce();
            assertThat(statusFor(trailingRecipient)).isEqualTo("SENT");
            releaseFirstSend.countDown();
            firstRun.get(5, TimeUnit.SECONDS);

            assertThat(statusFor(firstRecipient)).isEqualTo("SENT");
            assertThat(statusFor(secondRecipient)).isEqualTo("SENT");
            var sentMessages = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(mail, times(2)).send(sentMessages.capture());
            assertThat(sentMessages.getAllValues().stream().map(message -> message.getTo()[0]))
                    .containsExactlyInAnyOrder(firstRecipient, secondRecipient);
            assertThat(attemptsFor(trailingRecipient)).isEqualTo(2);
        } finally {
            releaseFirstSend.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void cancelledAppointmentDoesNotReceiveRetriedConfirmation() {
        var recipient = "superseded-confirmation-" + UUID.randomUUID() + "@example.com";
        var confirmation = event(AppointmentEmailEvent.Type.CONFIRMED, recipient);
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> events.publishEvent(confirmation));

        doThrow(new MailSendException("SMTP unavailable"))
                .doNothing().when(mail).send(any(SimpleMailMessage.class));
        worker.runOnce();
        assertThat(statusFor(recipient, "CONFIRMED")).isEqualTo("RETRY");

        appointments.updateStatus(confirmation.appointmentId(), AppointmentStatus.CANCELLED);
        worker.runOnce();
        assertThat(statusFor(recipient, "CANCELLED")).isEqualTo("SENT");

        jdbc.update("""
                UPDATE terminko.appointment_email_outbox SET next_attempt_at = now() - interval '1 second'
                WHERE appointment_id = ? AND event_type = 'CONFIRMED'
                """, confirmation.appointmentId());
        worker.runOnce();
        assertThat(statusFor(recipient, "CONFIRMED")).isEqualTo("CANCELLED");
        var messages = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, times(2)).send(messages.capture());
        assertThat(messages.getAllValues().get(0).getSubject()).contains("Potvrda");
        assertThat(messages.getAllValues().get(1).getSubject()).contains("Otkazan");
    }

    @Test
    void rescheduleDoesNotSendRetriedMessageWithOldTime() {
        var recipient = "superseded-reschedule-" + UUID.randomUUID() + "@example.com";
        var first = event(AppointmentEmailEvent.Type.RESCHEDULED, recipient);
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> events.publishEvent(first));
        var firstId = jdbc.queryForObject("""
                SELECT id FROM terminko.appointment_email_outbox WHERE appointment_id = ?
                """, Long.class, first.appointmentId());

        doThrow(new MailSendException("SMTP unavailable"))
                .doNothing().when(mail).send(any(SimpleMailMessage.class));
        worker.runOnce();
        assertThat(statusById(firstId)).isEqualTo("RETRY");

        var laterStart = first.startsAt().plusHours(2);
        jdbc.update("""
                UPDATE terminko.appointments SET starts_at = ?, ends_at = ?, local_date = ?
                WHERE id = ?
                """, laterStart, laterStart.plusMinutes(30), laterStart.toLocalDate(), first.appointmentId());
        var later = new AppointmentEmailEvent(AppointmentEmailEvent.Type.RESCHEDULED,
                recipient, first.patientName(), first.doctorName(), laterStart,
                first.doctorTimeZone(), first.appointmentId(), first.doctorId());
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> events.publishEvent(later));
        worker.runOnce();
        assertThat(statusFor(recipient, "RESCHEDULED")).isEqualTo("SENT");

        jdbc.update("""
                UPDATE terminko.appointment_email_outbox SET next_attempt_at = now() - interval '1 second'
                WHERE id = ?
                """, firstId);
        worker.runOnce();
        assertThat(statusById(firstId)).isEqualTo("CANCELLED");
        verify(mail, times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void doctorChangeAtSameTimeSuppressesOldConfirmation() {
        var recipient = "changed-doctor-" + UUID.randomUUID() + "@example.com";
        var confirmation = event(AppointmentEmailEvent.Type.CONFIRMED, recipient);
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> events.publishEvent(confirmation));
        var newDoctorId = jdbc.queryForObject("""
                INSERT INTO terminko.doctors (full_name, address)
                VALUES ('Dr. Petra Horvat', 'Zagreb') RETURNING id
                """, Long.class);
        fixtureDoctors.add(newDoctorId);
        jdbc.update("UPDATE terminko.appointments SET doctor_id = ? WHERE id = ?",
                newDoctorId, confirmation.appointmentId());

        worker.runOnce();
        assertThat(statusFor(recipient, "CONFIRMED")).isEqualTo("CANCELLED");
        verifyNoInteractions(mail);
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

    private String statusFor(String recipient, String type) {
        return jdbc.query("""
                SELECT status FROM terminko.appointment_email_outbox
                WHERE recipient_email = ? AND event_type = ? ORDER BY id DESC LIMIT 1
                """, rs -> rs.next() ? rs.getString(1) : null, recipient, type);
    }

    private String statusById(long id) {
        return jdbc.queryForObject("SELECT status FROM terminko.appointment_email_outbox WHERE id = ?",
                String.class, id);
    }

    private AppointmentEmailEvent event(AppointmentEmailEvent.Type type, String recipient) {
        var startsAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(2).withNano(0);
        var doctorId = jdbc.queryForObject("""
                INSERT INTO terminko.doctors (full_name, address)
                VALUES ('Dr. Iva Novak', 'Zagreb') RETURNING id
                """, Long.class);
        fixtureDoctors.add(doctorId);
        var appointmentId = jdbc.queryForObject("""
                INSERT INTO terminko.appointments
                    (doctor_id, patient_name, patient_email, source, status,
                     starts_at, ends_at, local_date)
                VALUES (?, 'Ana', ?, 'ADMIN', ?::terminko.appointment_status, ?, ?, ?)
                RETURNING id
                """, Long.class, doctorId, recipient,
                type == AppointmentEmailEvent.Type.CANCELLED ? "CANCELLED" : "CONFIRMED",
                startsAt, startsAt.plusMinutes(30), startsAt.toLocalDate());
        fixtureAppointments.add(appointmentId);
        return new AppointmentEmailEvent(type, recipient, "Ana", "Dr. Iva Novak",
                startsAt, "Europe/Zagreb", appointmentId, doctorId);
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
