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
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;

@Entity
@Table(name = "doctor_schedule_rules", schema = "terminko")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class DoctorScheduleRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private DoctorScheduleRuleGroup group;

    @Column(name = "name", nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "recurrence_type", nullable = false)
    private ScheduleRecurrenceType recurrenceType;

    @Column(name = "dtstart_date", nullable = false)
    private LocalDate dtstartDate;

    @Column(name = "until_date")
    private LocalDate untilDate;

    @Column(name = "rrule")
    private String rrule;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "ends_next_day", nullable = false)
    private boolean endsNextDay;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "rule", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<DoctorScheduleRuleDate> dates = new ArrayList<>();

    public DoctorScheduleRule(
            Doctor doctor,
            DoctorScheduleRuleGroup group,
            String name,
            ScheduleRecurrenceType recurrenceType,
            LocalDate dtstartDate,
            LocalDate untilDate,
            String rrule,
            LocalTime startTime,
            LocalTime endTime,
            boolean endsNextDay
    ) {
        this.doctor = doctor;
        update(group, name, recurrenceType, dtstartDate, untilDate, rrule, startTime, endTime, endsNextDay);
    }

    public void update(
            DoctorScheduleRuleGroup group,
            String name,
            ScheduleRecurrenceType recurrenceType,
            LocalDate dtstartDate,
            LocalDate untilDate,
            String rrule,
            LocalTime startTime,
            LocalTime endTime,
            boolean endsNextDay
    ) {
        this.group = group;
        this.name = name;
        this.recurrenceType = recurrenceType;
        this.dtstartDate = dtstartDate;
        this.untilDate = untilDate;
        this.rrule = rrule;
        this.startTime = startTime;
        this.endTime = endTime;
        this.endsNextDay = endsNextDay;
    }

    public void replaceDates(List<LocalDate> workDates) {
        var requestedDates = new TreeSet<>(workDates == null ? List.<LocalDate>of() : workDates);
        dates.removeIf(date -> !requestedDates.contains(date.getWorkDate()));

        var existingDates = new HashSet<LocalDate>();
        dates.forEach(date -> existingDates.add(date.getWorkDate()));

        requestedDates.stream()
                .filter(workDate -> !existingDates.contains(workDate))
                .map(workDate -> new DoctorScheduleRuleDate(this, workDate))
                .forEach(dates::add);
    }

    public void deactivate() {
        this.active = false;
    }

    public void clearGroup() {
        this.group = null;
    }
}
