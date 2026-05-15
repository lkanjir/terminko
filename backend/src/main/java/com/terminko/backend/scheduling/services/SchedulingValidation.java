package com.terminko.backend.scheduling.services;

import com.terminko.backend.scheduling.dtos.ScheduleRuleRequest;
import com.terminko.backend.scheduling.entity.ScheduleRecurrenceType;
import com.terminko.backend.shared.exception.BusinessValidationException;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

final class SchedulingValidation {
    private SchedulingValidation() {}

    static void validateRule(ScheduleRuleRequest request){
        validateTimeWindow(request.startTime(), request.endTime(), request.endsNextDay());

        if (request.untilDate() != null && request.untilDate().isBefore(request.dtstartDate()))
            throw new BusinessValidationException("Schedule rule untilDate must be on or after dtstartDate.");

        if (request.recurrenceType() == ScheduleRecurrenceType.DATES) {
            if (request.rrule() != null)
                throw new BusinessValidationException("DATES schedule rule must not include rrule.");
            if (request.dates() == null || request.dates().isEmpty())
                throw new BusinessValidationException("DATES schedule rule requires at least one date.");
        }
    }

    private static void validateTimeWindow(LocalTime startTime, LocalTime endTime, boolean endsNextDay) {
        if ((!endsNextDay && !endTime.isAfter(startTime)) || (endsNextDay && endTime.isAfter(startTime)))
            throw new BusinessValidationException("Time window order is invalid.");
    }
}
