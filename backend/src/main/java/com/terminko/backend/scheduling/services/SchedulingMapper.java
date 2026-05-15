package com.terminko.backend.scheduling.services;

import com.terminko.backend.scheduling.dtos.ScheduleRuleGroupResponse;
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
}
