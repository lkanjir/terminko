package com.terminko.backend.scheduling;

import com.terminko.backend.scheduling.dtos.AppointmentCreateRequest;
import com.terminko.backend.scheduling.dtos.AppointmentDetailsUpdateRequest;
import com.terminko.backend.scheduling.dtos.AppointmentResponse;
import com.terminko.backend.scheduling.dtos.AppointmentRescheduleRequest;
import com.terminko.backend.scheduling.dtos.AppointmentStatusUpdateRequest;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import com.terminko.backend.scheduling.services.AppointmentService;
import com.terminko.backend.shared.ApiEndpoints;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
public class AppointmentController {
    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping(ApiEndpoints.Scheduling.APPOINTMENTS)
    ResponseEntity<AppointmentResponse> createAppointment(@Valid @RequestBody AppointmentCreateRequest request,
                                                          Authentication authentication) {
        var source = AppointmentCreationPolicy.resolveSource(request.source(), authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.createAppointment(request, source));
    }

    @GetMapping(ApiEndpoints.Scheduling.APPOINTMENT)
    AppointmentResponse getAppointment(@Valid @NotNull @Positive @PathVariable Long id) {
        return appointmentService.getAppointment(id);
    }

    @GetMapping(ApiEndpoints.Scheduling.APPOINTMENTS)
    List<AppointmentResponse> getAppointments(
            @RequestParam(required = false) @Positive Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) AppointmentStatus status
    ) {
        return appointmentService.getAppointments(doctorId, from, to, status);
    }

    @PatchMapping(ApiEndpoints.Scheduling.APPOINTMENT_STATUS)
    AppointmentResponse updateStatus(
            @Valid @NotNull @Positive @PathVariable Long id,
            @Valid @RequestBody AppointmentStatusUpdateRequest request
    ) {
        return appointmentService.updateStatus(id, request.status());
    }

    @PatchMapping(ApiEndpoints.Scheduling.APPOINTMENT_RESCHEDULE)
    AppointmentResponse rescheduleAppointment(
            @Valid @NotNull @Positive @PathVariable Long id,
            @Valid @RequestBody AppointmentRescheduleRequest request
    ) {
        return appointmentService.rescheduleAppointment(id, request);
    }

    @Operation(
            summary = "Replace appointment patient details",
            description = "All four JSON keys (patientName, patientPhone, patientEmail, reason) are required. "
                    + "Null or blank clears a field. Doctor, time, status, source, call and idempotency key stay unchanged."
    )
    @PutMapping(ApiEndpoints.Scheduling.APPOINTMENT_DETAILS)
    AppointmentResponse updateDetails(
            @Valid @NotNull @Positive @PathVariable Long id,
            @Valid @RequestBody AppointmentDetailsUpdateRequest request
    ) {
        return appointmentService.updateDetails(id, request);
    }
}
