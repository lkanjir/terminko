package com.terminko.backend.scheduling.notifications;

import com.terminko.backend.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@Import(PostgresTestConfiguration.class)
@SpringBootTest(properties = {
        "terminko.email.enabled=true",
        "terminko.email.from=termini@example.com",
        "terminko.email.initial-delay-ms=3600000",
        "terminko.email.reminder-initial-delay-ms=3600000",
        "spring.mail.host=smtp.example.com"
})
class AppointmentEmailReminderIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired AppointmentEmailReminderScheduler reminders;
    @Autowired AppointmentEmailOutboxWorker worker;
    @MockitoBean JavaMailSender mail;

    private final List<Long> appointmentIds = new ArrayList<>();
    private final List<Long> doctorIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (var appointmentId : appointmentIds) {
            jdbc.update("DELETE FROM terminko.appointment_email_outbox WHERE appointment_id = ?", appointmentId);
            jdbc.update("DELETE FROM terminko.appointments WHERE id = ?", appointmentId);
        }
        for (var doctorId : doctorIds) {
            jdbc.update("DELETE FROM terminko.doctors WHERE id = ?", doctorId);
        }
    }

    @Test
    void enqueuesOnceWithin24HoursAndSendsCroatianReminder() {
        var start = OffsetDateTime.now(ZoneOffset.UTC).plusHours(25);
        var id = appointment(start, "first@example.com");
        reminders.runOnce();
        assertThat(reminderCount(id)).isZero();

        start = OffsetDateTime.now(ZoneOffset.UTC).plusHours(23);
        move(id, start);
        reminders.runOnce();
        reminders.runOnce();
        assertThat(reminderCount(id)).isEqualTo(1);
        assertThat(status(id, start)).isEqualTo("PENDING");

        worker.runOnce();
        assertThat(status(id, start)).isEqualTo("SENT");
        var message = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(message.capture());
        assertThat(message.getValue().getSubject()).contains("Podsjetnik");
        assertThat(message.getValue().getTo()).containsExactly("first@example.com");
        worker.runOnce();
        verify(mail, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void rescheduleCancelsStaleReminderBeforeSending() {
        var originalStart = OffsetDateTime.now(ZoneOffset.UTC).plusHours(20);
        var id = appointment(originalStart, "old@example.com");
        reminders.runOnce();
        assertThat(status(id, originalStart)).isEqualTo("PENDING");

        var newStart = originalStart.plusMinutes(30);
        jdbc.update("""
                UPDATE terminko.appointments SET starts_at = ?, ends_at = ?, local_date = ?
                WHERE id = ?
                """, newStart, newStart.plusMinutes(30), newStart.toLocalDate(), id);
        worker.runOnce();
        assertThat(status(id, originalStart)).isEqualTo("CANCELLED");
        verifyNoInteractions(mail);

        reminders.runOnce();
        reminders.runOnce();
        assertThat(status(id, newStart)).isEqualTo("PENDING");
        assertThat(reminderCount(id)).isEqualTo(2);
        worker.runOnce();
        verify(mail).send(any(SimpleMailMessage.class));
        assertThat(status(id, newStart)).isEqualTo("SENT");
    }

    @Test
    void recipientEditCancelsOldAddressAndQueuesNewOne() {
        var start = OffsetDateTime.now(ZoneOffset.UTC).plusHours(20);
        var id = appointment(start, "old@example.com");
        reminders.runOnce();
        jdbc.update("UPDATE terminko.appointments SET patient_email = 'new@example.com' WHERE id = ?", id);

        worker.runOnce();
        assertThat(statusForRecipient(id, "old@example.com")).isEqualTo("CANCELLED");
        verifyNoInteractions(mail);
        reminders.runOnce();
        assertThat(statusForRecipient(id, "new@example.com")).isEqualTo("PENDING");
        worker.runOnce();
        var message = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(message.capture());
        assertThat(message.getValue().getTo()).containsExactly("new@example.com");
    }

    @Test
    void doctorChangeCanQueueNewReminderAfterOldOneWasSent() {
        var start = OffsetDateTime.now(ZoneOffset.UTC).plusHours(20);
        var id = appointment(start, "doctor-change@example.com");
        reminders.runOnce();
        worker.runOnce();
        assertThat(reminderCount(id)).isEqualTo(1);

        var newDoctorId = doctor();
        jdbc.update("UPDATE terminko.appointments SET doctor_id = ? WHERE id = ?", newDoctorId, id);
        reminders.runOnce();
        assertThat(reminderCount(id)).isEqualTo(2);
        assertThat(jdbc.queryForObject("""
                SELECT status FROM terminko.appointment_email_outbox
                WHERE appointment_id = ? AND event_type = 'REMINDER' AND doctor_id = ?
                """, String.class, id, newDoctorId)).isEqualTo("PENDING");
    }

    @Test
    void cancelledAppointmentCannotReceiveReminder() {
        var start = OffsetDateTime.now(ZoneOffset.UTC).plusHours(20);
        var id = appointment(start, "cancelled@example.com");
        reminders.runOnce();
        jdbc.update("UPDATE terminko.appointments SET status = 'CANCELLED' WHERE id = ?", id);

        worker.runOnce();
        reminders.runOnce();
        assertThat(status(id, start)).isEqualTo("CANCELLED");
        verifyNoInteractions(mail);
        assertThat(reminderCount(id)).isEqualTo(1);
    }

    private long appointment(OffsetDateTime start, String recipient) {
        var doctorId = doctor();
        var id = jdbc.queryForObject("""
                INSERT INTO terminko.appointments
                    (doctor_id, patient_name, patient_email, source, status,
                     starts_at, ends_at, local_date)
                VALUES (?, 'Ana', ?, 'ADMIN', 'CONFIRMED', ?, ?, ?) RETURNING id
                """, Long.class, doctorId, recipient, start, start.plusMinutes(30), start.toLocalDate());
        appointmentIds.add(id);
        return id;
    }

    private long doctor() {
        var doctorId = jdbc.queryForObject("""
                INSERT INTO terminko.doctors (full_name, address, time_zone)
                VALUES ('Dr. Reminder Test', 'Zagreb', 'Europe/Zagreb') RETURNING id
                """, Long.class);
        doctorIds.add(doctorId);
        return doctorId;
    }

    private void move(long id, OffsetDateTime start) {
        jdbc.update("""
                UPDATE terminko.appointments SET starts_at = ?, ends_at = ?, local_date = ?
                WHERE id = ?
                """, start, start.plusMinutes(30), LocalDate.from(start), id);
    }

    private int reminderCount(long id) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM terminko.appointment_email_outbox
                WHERE appointment_id = ? AND event_type = 'REMINDER'
                """, Integer.class, id);
    }

    private String status(long id, OffsetDateTime start) {
        return jdbc.queryForObject("""
                SELECT status FROM terminko.appointment_email_outbox
                WHERE appointment_id = ? AND event_type = 'REMINDER' AND starts_at = ?
                """, String.class, id, start);
    }

    private String statusForRecipient(long id, String recipient) {
        return jdbc.queryForObject("""
                SELECT status FROM terminko.appointment_email_outbox
                WHERE appointment_id = ? AND event_type = 'REMINDER' AND recipient_email = ?
                """, String.class, id, recipient);
    }
}
