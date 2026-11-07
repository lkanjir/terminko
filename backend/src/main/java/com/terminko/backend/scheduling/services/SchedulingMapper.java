package com.terminko.backend.scheduling.services;

import com.terminko.backend.scheduling.dtos.*;
import com.terminko.backend.scheduling.entity.*;
import org.springframework.stereotype.Component;

@Component
public class SchedulingMapper {
    public ScheduleRuleGroupResponse toResponse(DoctorScheduleRuleGroup group){
        return new ScheduleRuleGroupResponse(
                group.getId(),
                group.getDoctor().getId(),
                group.getName(),
                group.getCreatedAt(),
                group.getUpdatedAt()
        );
    }

    public ScheduleRuleResponse toResponse(DoctorScheduleRule rule) {
        var dates = rule.getDates().stream()
                .map(DoctorScheduleRuleDate::getWorkDate)
                .sorted()
                .toList();

        return new ScheduleRuleResponse(
                rule.getId(),
                rule.getDoctor().getId(),
                rule.getGroup() == null ? null : rule.getGroup().getId(),
                rule.getName(),
                rule.getRecurrenceType(),
                rule.getDtstartDate(),
                rule.getUntilDate(),
                rule.getRrule(),
                dates,
                rule.getStartTime(),
                rule.getEndTime(),
                rule.isEndsNextDay(),
                rule.isActive(),
                rule.getCreatedAt(),
                rule.getUpdatedAt()
        );
    }

    public ScheduleOverrideResponse toResponse(DoctorScheduleOverride override) {
        var windows = override.getWindows().stream()
                .map(window -> new TimeWindowResponse(
                        window.getStartTime(),
                        window.getEndTime(),
                        window.isEndsNextDay()
                ))
                .toList();

        return new ScheduleOverrideResponse(
                override.getId(),
                override.getDoctor().getId(),
                override.getLocalDate(),
                override.getMode(),
                override.getReason(),
                windows,
                override.getCreatedAt(),
                override.getUpdatedAt()
        );
    }

    public AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getDoctor().getId(),
                appointment.getDoctor().getFullName(),
                appointment.getCall() == null ? null : appointment.getCall().getId(),
                appointment.getPatientName(),
                appointment.getPatientPhone(),
                appointment.getReason(),
                appointment.getSource(),
                appointment.getStatus(),
                appointment.getStartsAt(),
                appointment.getEndsAt(),
                appointment.getLocalDate(),
                appointment.getIdempotencyKey(),
                appointment.getCancelledAt(),
                appointment.getCreatedAt(),
                appointment.getUpdatedAt(),
                appointment.getPatientEmail()
        );
    }
}
