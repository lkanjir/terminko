package com.terminko.backend.scheduling.services;

import com.terminko.backend.scheduling.dtos.ScheduleOverrideResponse;
import com.terminko.backend.scheduling.dtos.ScheduleRuleGroupResponse;
import com.terminko.backend.scheduling.dtos.ScheduleRuleResponse;
import com.terminko.backend.scheduling.dtos.TimeWindowResponse;
import com.terminko.backend.scheduling.entity.DoctorScheduleOverride;
import com.terminko.backend.scheduling.entity.DoctorScheduleRule;
import com.terminko.backend.scheduling.entity.DoctorScheduleRuleDate;
import com.terminko.backend.scheduling.entity.DoctorScheduleRuleGroup;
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
}
