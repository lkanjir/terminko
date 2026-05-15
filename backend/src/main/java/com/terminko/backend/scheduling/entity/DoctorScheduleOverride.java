package com.terminko.backend.scheduling.entity;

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
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "doctor_schedule_overrides", schema = "terminko")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class DoctorScheduleOverride {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Column(name = "local_date", nullable = false)
    private LocalDate localDate;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "mode", nullable = false)
    private ScheduleOverrideMode mode;

    @Column(name = "reason")
    private String reason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "override", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DoctorScheduleOverrideWindow> windows = new ArrayList<>();

    public DoctorScheduleOverride(Doctor doctor, LocalDate localDate, ScheduleOverrideMode mode, String reason) {
        this.doctor = doctor;
        this.localDate = localDate;
        update(mode, reason);
    }

    public void update(ScheduleOverrideMode mode, String reason) {
        this.mode = mode;
        this.reason = reason;
    }

    public void replaceWindows(List<DoctorScheduleOverrideWindow> newWindows) {
        windows.clear();
        newWindows.forEach(window -> {
            window.attachTo(this);
            windows.add(window);
        });
    }
}