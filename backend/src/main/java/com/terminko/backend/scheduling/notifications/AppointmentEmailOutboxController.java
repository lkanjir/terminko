package com.terminko.backend.scheduling.notifications;

import com.terminko.backend.scheduling.repos.AppointmentRepository;
import com.terminko.backend.shared.ApiEndpoints;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import jakarta.validation.constraints.Positive;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
public class AppointmentEmailOutboxController {
    private final AppointmentRepository appointments;
    private final JdbcTemplate jdbc;

    public AppointmentEmailOutboxController(AppointmentRepository appointments, JdbcTemplate jdbc) {
        this.appointments = appointments;
        this.jdbc = jdbc;
    }

    @GetMapping(ApiEndpoints.Scheduling.APPOINTMENT_EMAIL_NOTIFICATIONS)
    List<AppointmentEmailDeliveryResponse> getEmailNotifications(@Positive @PathVariable Long id) {
        if (!appointments.existsById(id))
            throw new ResourceNotFoundException("Appointment not found: " + id);
        return jdbc.query("""
                SELECT id, event_type, recipient_email, status, attempt_count,
                       next_attempt_at, sent_at, last_error, created_at
                FROM terminko.appointment_email_outbox
                WHERE appointment_id = ? ORDER BY id
                """, (rs, rowNum) -> new AppointmentEmailDeliveryResponse(
                        rs.getLong("id"),
                        AppointmentEmailEvent.Type.valueOf(rs.getString("event_type")),
                        rs.getString("recipient_email"),
                        rs.getString("status"),
                        rs.getInt("attempt_count"),
                        rs.getObject("next_attempt_at", OffsetDateTime.class),
                        rs.getObject("sent_at", OffsetDateTime.class),
                        rs.getString("last_error"),
                        rs.getObject("created_at", OffsetDateTime.class)
                ), id);
    }
}
