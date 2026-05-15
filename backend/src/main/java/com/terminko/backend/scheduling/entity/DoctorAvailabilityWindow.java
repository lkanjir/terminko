package com.terminko.backend.scheduling.entity;

import com.terminko.backend.doctors.Doctor;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "doctor_availability_windows", schema = "terminko")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class DoctorAvailabilityWindow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Column(name = "local_date", nullable = false)
    private LocalDate localDate;

    @Column(name = "starts_at", nullable = false)
    private OffsetDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private OffsetDateTime endsAt;

    @CreationTimestamp
    @Column(name = "generated_at", nullable = false, updatable = false)
    private OffsetDateTime generatedAt;

    public DoctorAvailabilityWindow(Doctor doctor, LocalDate localDate, OffsetDateTime startsAt, OffsetDateTime endsAt) {
        this.doctor = doctor;
        this.localDate = localDate;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }
}