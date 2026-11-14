package com.terminko.backend.scheduling.notifications;

import jakarta.mail.MessagingException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.mail.autoconfigure.MailSenderAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SmtpTransportSecurityTest {
    @Test
    void refusesPlaintextSmtpBeforeSendingCredentialsEvenIfStarttlsEnableIsDisabled() throws Exception {
        try (var server = new ServerSocket(0); var executor = Executors.newSingleThreadExecutor()) {
            server.setSoTimeout(5000);
            var session = executor.submit(() -> {
                var commands = new ArrayList<String>();
                try (var socket = server.accept()) {
                    socket.setSoTimeout(5000);
                    var reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
                    var writer = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.US_ASCII);
                    writer.println("220 localhost SMTP test");
                    String command;
                    while ((command = reader.readLine()) != null) {
                        commands.add(command);
                        if (command.startsWith("EHLO")) {
                            writer.println("250-localhost");
                            writer.println("250 AUTH PLAIN LOGIN");
                        } else if (command.startsWith("QUIT")) {
                            writer.println("221 Bye");
                            break;
                        } else writer.println("500 Unsupported");
                    }
                }
                return commands;
            });
            new ApplicationContextRunner()
                    .withInitializer(new ConfigDataApplicationContextInitializer())
                    .withConfiguration(AutoConfigurations.of(MailSenderAutoConfiguration.class))
                    .withPropertyValues("spring.mail.host=127.0.0.1", "spring.mail.port=" + server.getLocalPort(),
                            "spring.mail.username=test-user", "spring.mail.password=test-only-password",
                            "spring.mail.properties.mail.smtp.starttls.enable=false")
                    .run(context -> {
                        var sender = context.getBean(JavaMailSenderImpl.class);
                        assertThat(sender.getJavaMailProperties().getProperty("mail.smtp.ssl.checkserveridentity")).isEqualTo("true");
                        assertThatThrownBy(sender::testConnection).isInstanceOf(MessagingException.class)
                                .hasMessageContaining("STARTTLS is required");
                    });
            assertThat(session.get(6, TimeUnit.SECONDS)).anyMatch(command -> command.startsWith("EHLO"))
                    .noneMatch(command -> command.startsWith("AUTH") || command.startsWith("MAIL"));
        }
    }
}
