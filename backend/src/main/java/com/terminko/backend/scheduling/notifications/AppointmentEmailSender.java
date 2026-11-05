package com.terminko.backend.scheduling.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
@ConditionalOnProperty(name = "terminko.email.enabled", havingValue = "true")
public class AppointmentEmailSender {
    private static final Logger log = LoggerFactory.getLogger(AppointmentEmailSender.class);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d. M. uuuu. 'u' HH:mm", Locale.forLanguageTag("hr-HR"));

    private final JavaMailSender mailSender;
    private final String from;

    public AppointmentEmailSender(JavaMailSender mailSender,
                                  @Value("${terminko.email.from:}") String from,
                                  @Value("${spring.mail.host:}") String host) {
        if (!StringUtils.hasText(from) || !StringUtils.hasText(host)) {
            throw new IllegalStateException("SMTP_HOST and EMAIL_FROM are required when appointment email is enabled.");
        }
        this.mailSender = mailSender;
        this.from = from;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendAfterCommit(AppointmentEmailEvent event) {
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(event.patientEmail());
        message.setSubject(switch (event.type()) {
            case CONFIRMED -> "Potvrda termina - Terminko";
            case CANCELLED -> "Otkazan termin - Terminko";
            case RESCHEDULED -> "Promijenjen termin - Terminko";
        });
        var dateTime = event.startsAt().atZoneSameInstant(ZoneId.of(event.doctorTimeZone())).format(DATE_TIME);
        var greeting = StringUtils.hasText(event.patientName()) ? "Poštovani/a " + event.patientName() + "," : "Poštovani/a,";
        var action = switch (event.type()) {
            case CONFIRMED -> "Vaš termin je potvrđen.";
            case CANCELLED -> "Vaš termin je otkazan.";
            case RESCHEDULED -> "Vaš termin je promijenjen.";
        };
        message.setText(greeting + "\n\n" + action + "\nLiječnik: " + event.doctorName()
                + "\nVrijeme: " + dateTime + " (" + event.doctorTimeZone() + ")\n\nTerminko");
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            // The appointment transaction is already committed. Report delivery failure without changing its result.
            log.error("Failed to send {} appointment email to {}", event.type(), event.patientEmail(), ex);
        }
    }
}
