package com.terminko.backend.scheduling;

import com.terminko.backend.scheduling.dtos.AvailabilityDoctorResponse;
import com.terminko.backend.scheduling.dtos.AvailabilitySlotResponse;
import com.terminko.backend.scheduling.services.AvailabilityQueryService;
import com.terminko.backend.shared.ApiEndpoints;
import com.terminko.backend.shared.DateTimeExtensions;
import com.terminko.backend.shared.exception.BusinessValidationException;
import jakarta.validation.constraints.Positive;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@RestController
public class AvailabilityController {
    private final AvailabilityQueryService availabilityQueryService;
    private final Clock clock;

    AvailabilityController(AvailabilityQueryService availabilityQueryService, Clock clock) {
        this.availabilityQueryService = availabilityQueryService;
        this.clock = clock;
    }

    @Autowired
    public AvailabilityController(AvailabilityQueryService availabilityQueryService) {
        this(availabilityQueryService, Clock.system(DateTimeExtensions.DEFAULT_ZONE));
    }

    @GetMapping(ApiEndpoints.Scheduling.AVAILABILITY)
    List<AvailabilitySlotResponse> getAvailability(
            @RequestParam(required = false) @Positive Long doctorId,
            @RequestParam(required = false) @Positive Long specializationId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) @Positive Integer durationMinutes,
            @RequestParam(required = false) @Positive Integer limit
    ) {
        return availabilityQueryService.getAvailability(doctorId, specializationId, from, to, durationMinutes, limit);
    }

    @GetMapping(ApiEndpoints.Scheduling.AVAILABLE_DOCTORS)
    List<AvailabilityDoctorResponse> getAvailableDoctors(
            @RequestParam(required = false) @Positive Long specializationId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime at,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @Positive Integer durationMinutes,
            @RequestParam(required = false) @Positive Integer limit
    ) {
        var range = resolveRange(from, to, at, date);
        return availabilityQueryService.getAvailableDoctors(
                specializationId,
                range.from(),
                range.to(),
                durationMinutes,
                limit
        );
    }

    private record QueryRange(
            OffsetDateTime from,
            OffsetDateTime to
    ) {
    }

    private QueryRange resolveRange(OffsetDateTime from, OffsetDateTime to, OffsetDateTime at, LocalDate date) {
        if ((from == null) != (to == null))
            throw new BusinessValidationException("Availability range requires both from and to.");

        var selectorCount = (from != null ? 1 : 0) + (at != null ? 1 : 0) + (date != null ? 1 : 0);
        if (selectorCount > 1) throw new BusinessValidationException("Choose exactly one availability range selector.");

        if (from != null) return new QueryRange(from, to);
        if (at != null) return new QueryRange(at, at.plusDays(1));
        if (date != null) {
            var start = date.atStartOfDay(DateTimeExtensions.DEFAULT_ZONE).toOffsetDateTime();
            var end = date.plusDays(1).atStartOfDay(DateTimeExtensions.DEFAULT_ZONE).toOffsetDateTime();
            return new QueryRange(start, end);
        }
        var now = OffsetDateTime.now(clock);
        return new QueryRange(now, now.plusDays(1));
    }



}
