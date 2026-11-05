package com.terminko.backend.doctors;

import com.terminko.backend.specializations.Specialization;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "doctors", schema = "terminko")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Doctor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "is_active", nullable = false)
    private boolean isActive;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @Column(name = "address", nullable = false)
    private String address;

    @Column(name = "email")
    private String email;

    @Column(name = "phone_number")
    private String phoneNumber;

    @Column(name = "default_appointment_minutes", nullable = false)
    private Integer defaultAppointmentMinutes;

    @Column(name = "time_zone", nullable = false)
    private String timeZone;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "doctor_specializations",
            schema = "terminko",
            joinColumns = @JoinColumn(name = "doctor_id"),
            inverseJoinColumns = @JoinColumn(name = "specialization_id")
    )
    @OrderBy("name ASC")
    private Set<Specialization> specializations = new LinkedHashSet<>();

    public Doctor(
            String fullName,
            String address,
            String email,
            String phoneNumber,
            Set<Specialization> specializations,
            Integer defaultAppointmentMinutes,
            String timeZone
    ) {
        this.fullName = fullName;
        this.address = address;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.specializations.addAll(specializations);
        this.isActive = true;
        this.defaultAppointmentMinutes = defaultAppointmentMinutes;
        this.timeZone = timeZone;
    }

    public void update(
            String fullName,
            String address,
            String email,
            String phoneNumber,
            Set<Specialization> specializations,
            Integer defaultAppointmentMinutes,
            String timeZone
    ) {
        this.fullName = fullName;
        this.address = address;
        this.email = email;
        this.phoneNumber = phoneNumber;
        replaceSpecializations(specializations);
        this.defaultAppointmentMinutes = defaultAppointmentMinutes;
        this.timeZone = timeZone;
    }

    private void replaceSpecializations(Set<Specialization> specializations) {
        this.specializations.clear();
        this.specializations.addAll(specializations);
    }

    public void setActive(boolean active) {
        this.isActive = active;
    }
}
