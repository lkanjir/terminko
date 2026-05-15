package com.terminko.backend.scheduling.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "doctor_schedule_rule_dates", schema = "terminko")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class DoctorScheduleRuleDate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id", nullable = false)
    private DoctorScheduleRule rule;

    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    public DoctorScheduleRuleDate(DoctorScheduleRule rule, LocalDate workDate) {
        this.rule = rule;
        this.workDate = workDate;
    }
}