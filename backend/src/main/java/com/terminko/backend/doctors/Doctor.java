package com.terminko.backend.doctors;

import com.terminko.backend.specializations.Specialization;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Generated;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.sql.Timestamp;
import java.time.LocalDateTime;

@Entity
@Table(name="doctors",schema = "terminko")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Doctor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name",nullable = false)
    private String fullName;

    @Column(name = "is_active",nullable = false)
    private boolean isActive;

    @Column(name="created_at",nullable = false,updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name="updated_at",nullable = false)
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @Column(name = "address",nullable = false)
    private String address;

    @Column(name = "default_appointment_minutes", nullable = false)
    private Integer defaultAppointmentMinutes;

    @Column(name = "time_zone", nullable = false)
    private String timeZone;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name = "specialization_id")
    private Specialization specialization;

    public Doctor(String full_name,String address,Specialization specialization,Integer defaultAppointmentMinutes,String timeZone){
        this.fullName=full_name;
        this.address=address;
        this.specialization=specialization;
        this.isActive=true;
        this.defaultAppointmentMinutes=defaultAppointmentMinutes;
        this.timeZone=timeZone;
    }

    public void update(String full_name,String address,Specialization specialization,Integer defaultAppointmentMinutes,String timeZone){
        this.fullName=full_name;
        this.address=address;
        this.specialization=specialization;
        this.defaultAppointmentMinutes=defaultAppointmentMinutes;
        this.timeZone=timeZone;
    }
}
