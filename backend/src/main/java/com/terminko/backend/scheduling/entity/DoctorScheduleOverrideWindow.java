package com.terminko.backend.scheduling.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Entity
@Table(name = "doctor_schedule_override_windows", schema = "terminko")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class DoctorScheduleOverrideWindow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "override_id", nullable = false)
    private DoctorScheduleOverride override;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "ends_next_day", nullable = false)
    private boolean endsNextDay;

    public DoctorScheduleOverrideWindow(LocalTime startTime, LocalTime endTime, boolean endsNextDay) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.endsNextDay = endsNextDay;
    }

    public void attachTo(DoctorScheduleOverride override) {
        this.override = override;
    }
}