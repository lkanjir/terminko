package com.terminko.backend.scheduling.entity;

import com.terminko.backend.calls.entity.Call;
import com.terminko.backend.doctors.Doctor;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "appointments", schema = "terminko")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Appointment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "call_id")
    private Call call;

    @Column(name = "patient_name")
    private String patientName;

    @Column(name = "patient_phone")
    private String patientPhone;

    @Column(name = "patient_email", length = 320)
    private String patientEmail;

    @Column(name = "reason")
    private String reason;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "source", nullable = false)
    private AppointmentSource source;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false)
    private AppointmentStatus status;

    @Column(name = "starts_at", nullable = false)
    private OffsetDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private OffsetDateTime endsAt;

    @Column(name = "local_date", nullable = false)
    private LocalDate localDate;

    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "create_request_sha256", length = 64)
    private String createRequestSha256;

    @Column(name = "cancelled_at")
    private OffsetDateTime cancelledAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public Appointment(
            Doctor doctor,
            Call call,
            String patientName,
            String patientPhone,
            String reason,
            AppointmentSource source,
            AppointmentStatus status,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt,
            LocalDate localDate,
            String idempotencyKey,
            String patientEmail
    ) {
        this.doctor = doctor;
        this.call = call;
        this.patientName = patientName;
        this.patientPhone = patientPhone;
        this.patientEmail = patientEmail;
        this.reason = reason;
        this.source = source;
        this.status = status;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.localDate = localDate;
        this.idempotencyKey = idempotencyKey;
        this.cancelledAt = status == AppointmentStatus.CANCELLED ? OffsetDateTime.now() : null;
    }

    public Appointment(Doctor doctor, Call call, String patientName, String patientPhone, String reason,
                       AppointmentSource source, AppointmentStatus status, OffsetDateTime startsAt,
                       OffsetDateTime endsAt, LocalDate localDate, String idempotencyKey) {
        this(doctor, call, patientName, patientPhone, reason, source, status,
                startsAt, endsAt, localDate, idempotencyKey, null);
    }

    public void updateStatus(AppointmentStatus status) {
        this.status = status;
        this.cancelledAt = status == AppointmentStatus.CANCELLED ? OffsetDateTime.now() : null;
    }

    public void reschedule(Doctor doctor, OffsetDateTime startsAt, OffsetDateTime endsAt, LocalDate localDate) {
        this.doctor = doctor;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.localDate = localDate;
    }

    public void updateDetails(String patientName, String patientPhone, String patientEmail, String reason) {
        this.patientName = patientName;
        this.patientPhone = patientPhone;
        this.patientEmail = patientEmail;
        this.reason = reason;
    }

    public void recordCreateRequestSha256(String fingerprint) {
        this.createRequestSha256 = fingerprint;
    }
}
