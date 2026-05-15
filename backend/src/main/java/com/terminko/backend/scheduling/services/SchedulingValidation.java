package com.terminko.backend.scheduling.services;

import com.terminko.backend.scheduling.dtos.ScheduleOverrideRequest;
import com.terminko.backend.scheduling.dtos.ScheduleRuleRequest;
import com.terminko.backend.scheduling.dtos.TimeWindowRequest;
import com.terminko.backend.scheduling.entity.ScheduleOverrideMode;
import com.terminko.backend.scheduling.entity.ScheduleRecurrenceType;
import com.terminko.backend.shared.exception.BusinessValidationException;
import net.fortuna.ical4j.model.Recur;

import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

final class SchedulingValidation {
    private SchedulingValidation() {}

    static void validateRule(ScheduleRuleRequest request) {
        validateTimeWindow(request.startTime(), request.endTime(), request.endsNextDay());

        if (request.untilDate() != null && request.untilDate().isBefore(request.dtstartDate()))
            throw new BusinessValidationException("Schedule rule untilDate must be on or after dtstartDate.");

        if (request.recurrenceType() == ScheduleRecurrenceType.RRULE) {
            if (request.rrule() == null || request.rrule().isBlank())
                throw new BusinessValidationException("RRULE schedule rule requires rrule.");
            if (request.dates() != null && !request.dates().isEmpty())
                throw new BusinessValidationException("RRULE schedule rule must not include dates.");
            validateRrule(request.rrule());
        }

        if (request.recurrenceType() == ScheduleRecurrenceType.DATES) {
            if (request.rrule() != null)
                throw new BusinessValidationException("DATES schedule rule must not include rrule.");
            if (request.dates() == null || request.dates().isEmpty())
                throw new BusinessValidationException("DATES schedule rule requires at least one date.");
        }
    }

    static void validateOverride(ScheduleOverrideRequest request) {
        var windows = normalizedWindows(request.windows());

        if (request.mode() == ScheduleOverrideMode.CLOSED && !windows.isEmpty()) {
            throw new BusinessValidationException("CLOSED override must not include windows.");
        }

        if ((request.mode() == ScheduleOverrideMode.ADD || request.mode() == ScheduleOverrideMode.REPLACE)
                && windows.isEmpty()) {
            throw new BusinessValidationException(request.mode() + " override requires at least one window.");
        }

        windows.forEach(window -> validateTimeWindow(window.startTime(), window.endTime(), window.endsNextDay()));
    }

    static List<TimeWindowRequest> normalizedWindows(List<TimeWindowRequest> windows) {
        return windows == null ? List.of() : windows;
    }

    static void validateDuration(Integer durationMinutes) {
        if (durationMinutes == null || durationMinutes < 5 || durationMinutes > 240 || durationMinutes % 5 != 0) {
            throw new BusinessValidationException("Duration must be between 5 and 240 minutes and divisible by 5.");
        }
    }

    private static void validateTimeWindow(LocalTime startTime, LocalTime endTime, boolean endsNextDay) {
        if ((!endsNextDay && !endTime.isAfter(startTime)) || (endsNextDay && endTime.isAfter(startTime)))
            throw new BusinessValidationException("Time window order is invalid.");
    }

    private static void validateRrule(String rrule){
        var trimmed = rrule.trim();
        var normalized = trimmed.toUpperCase(Locale.ROOT);

        if(normalized.contains("COUNT=") || normalized.contains("UNTIL="))
            throw new BusinessValidationException("RRULE must not include COUNT or UNTIL. Use untilDate instead.");

        try{
            new Recur<>(trimmed);
        }catch (RuntimeException ex){
            throw new BusinessValidationException("Invalid RRULE: " + rrule);
        }
    }

    static void validateSlotAligned(int minute, int second, int nano) {
        if (minute % 15 != 0 || second != 0 || nano != 0) {
            throw new BusinessValidationException("Appointment start must be aligned to a 15-minute slot.");
        }
    }
}
