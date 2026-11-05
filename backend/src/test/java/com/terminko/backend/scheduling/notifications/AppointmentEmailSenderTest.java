package com.terminko.backend.scheduling.notifications;

import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AppointmentEmailSenderTest {
    @Test
    void rendersCroatianConfirmationInDoctorsTimeZone() {
        var mail = mock(JavaMailSender.class);
        var sender = new AppointmentEmailSender(mail, "termini@example.com", "smtp.example.com");
        var event = new AppointmentEmailEvent(
                AppointmentEmailEvent.Type.CONFIRMED,
                "pacijent@example.com", "Ana Horvat", "Dr. Iva Novak",
                OffsetDateTime.parse("2026-11-10T08:00:00Z"), "Europe/Zagreb"
        );

        sender.sendAfterCommit(event);

        var messages = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(messages.capture());
        var message = messages.getValue();
        assertTrue(message.getSubject().contains("Potvrda termina"));
        assertTrue(message.getText().contains("10. 11. 2026. u 09:00"));
        assertTrue(message.getText().contains("Dr. Iva Novak"));
        assertTrue(message.getText().contains("Ana Horvat"));
    }

    @Test
    void deliveryFailureDoesNotUndoCommittedAppointment() {
        var mail = mock(JavaMailSender.class);
        doThrow(new MailSendException("SMTP unavailable")).when(mail).send(any(SimpleMailMessage.class));
        var sender = new AppointmentEmailSender(mail, "termini@example.com", "smtp.example.com");
        var event = new AppointmentEmailEvent(
                AppointmentEmailEvent.Type.CANCELLED,
                "pacijent@example.com", null, "Dr. Iva Novak",
                OffsetDateTime.parse("2026-11-10T08:00:00Z"), "Europe/Zagreb"
        );

        assertDoesNotThrow(() -> sender.sendAfterCommit(event));
        verify(mail).send(any(SimpleMailMessage.class));
    }
}
