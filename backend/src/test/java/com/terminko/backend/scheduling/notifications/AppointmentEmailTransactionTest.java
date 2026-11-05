package com.terminko.backend.scheduling.notifications;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "terminko.email.enabled=true",
        "terminko.email.from=termini@example.com",
        "spring.mail.host=smtp.example.com"
})
class AppointmentEmailTransactionTest {
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired ApplicationEventPublisher events;
    @MockitoBean JavaMailSender mail;

    @Test
    void sendsOnlyAfterCommitAndNeverAfterRollback() {
        var event = new AppointmentEmailEvent(
                AppointmentEmailEvent.Type.CONFIRMED,
                "pacijent@example.com", "Ana", "Dr. Iva Novak",
                OffsetDateTime.parse("2026-11-10T09:00:00+01:00"), "Europe/Zagreb"
        );
        var transaction = new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {
            events.publishEvent(event);
            verifyNoInteractions(mail);
        });
        verify(mail, times(1)).send(any(SimpleMailMessage.class));

        transaction.executeWithoutResult(status -> {
            events.publishEvent(event);
            status.setRollbackOnly();
        });
        verify(mail, times(1)).send(any(SimpleMailMessage.class));
    }
}
