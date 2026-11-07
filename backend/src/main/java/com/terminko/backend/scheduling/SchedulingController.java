package com.terminko.backend.scheduling;

import com.terminko.backend.scheduling.dtos.*;
import com.terminko.backend.scheduling.services.ScheduleOverrideService;
import com.terminko.backend.scheduling.services.ScheduleRuleService;
import com.terminko.backend.shared.ApiEndpoints;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
public class SchedulingController {
    private final ScheduleRuleService scheduleRuleService;
    private final ScheduleOverrideService scheduleOverrideService;

    public SchedulingController(ScheduleRuleService scheduleRuleService, ScheduleOverrideService scheduleOverrideService) {
        this.scheduleRuleService = scheduleRuleService;
        this.scheduleOverrideService = scheduleOverrideService;
    }

    @GetMapping(ApiEndpoints.Scheduling.RULE_GROUPS)
    List<ScheduleRuleGroupResponse> getRuleGroups(
            @Valid @NotNull @Positive @PathVariable Long doctorId
    ){
        return scheduleRuleService.getGroups(doctorId);
    }

    @PostMapping(ApiEndpoints.Scheduling.RULE_GROUPS)
    ResponseEntity<ScheduleRuleGroupResponse> createRuleGroup(
            @Valid @NotNull @Positive @PathVariable Long doctorId,
            @Valid @RequestBody ScheduleRuleGroupRequest request
    ){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(scheduleRuleService.createGroup(doctorId, request));
    }

    @PutMapping(ApiEndpoints.Scheduling.RULE_GROUP)
    ScheduleRuleGroupResponse updateRuleGroup(
            @Valid @NotNull @Positive @PathVariable Long doctorId,
            @Valid @NotNull @Positive @PathVariable Long groupId,
            @Valid @RequestBody ScheduleRuleGroupRequest request
    ) {
        return scheduleRuleService.updateGroup(doctorId, groupId, request);
    }

    @DeleteMapping(ApiEndpoints.Scheduling.RULE_GROUP)
    ResponseEntity<Void> deleteRuleGroup(
            @Valid @NotNull @Positive @PathVariable Long doctorId,
            @Valid @NotNull @Positive @PathVariable Long groupId
    ) {
        scheduleRuleService.deleteGroup(doctorId, groupId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(ApiEndpoints.Scheduling.RULES)
    List<ScheduleRuleResponse> getRules(@Valid @NotNull @Positive @PathVariable Long doctorId) {
        return scheduleRuleService.getRules(doctorId);
    }

    @PostMapping(ApiEndpoints.Scheduling.RULES)
    ResponseEntity<ScheduleRuleResponse> createRule(
            @Valid @NotNull @Positive @PathVariable Long doctorId,
            @Valid @RequestBody ScheduleRuleRequest request
    ){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(scheduleRuleService.createRule(doctorId, request));
    }

    @PutMapping(ApiEndpoints.Scheduling.RULE)
    ScheduleRuleResponse updateRule(
            @Valid @NotNull @Positive @PathVariable Long doctorId,
            @Valid @NotNull @Positive @PathVariable Long ruleId,
            @Valid @RequestBody ScheduleRuleRequest request
    ) {
        return scheduleRuleService.updateRule(doctorId, ruleId, request);
    }

    @DeleteMapping(ApiEndpoints.Scheduling.RULE)
    ResponseEntity<Void> deleteRule(
            @Valid @NotNull @Positive @PathVariable Long doctorId,
            @Valid @NotNull @Positive @PathVariable Long ruleId
    ) {
        scheduleRuleService.deleteRule(doctorId, ruleId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(ApiEndpoints.Scheduling.OVERRIDES)
    List<ScheduleOverrideResponse> getOverrides(
            @Valid @NotNull @Positive @PathVariable Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return scheduleOverrideService.getOverrides(doctorId, from, to);
    }

    @PutMapping(ApiEndpoints.Scheduling.OVERRIDE)
    ScheduleOverrideResponse putOverride(
            @Valid @NotNull @Positive @PathVariable Long doctorId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate localDate,
            @Valid @RequestBody ScheduleOverrideRequest request
    ) {
        return scheduleOverrideService.putOverride(doctorId, localDate, request);
    }

    @PutMapping(ApiEndpoints.Scheduling.OVERRIDES_RANGE)
    List<ScheduleOverrideResponse> putOverrideRange(
            @Valid @NotNull @Positive @PathVariable Long doctorId,
            @Valid @RequestBody ScheduleOverrideRangeRequest request
    ) {
        return scheduleOverrideService.putOverrideRange(doctorId, request);
    }

    @DeleteMapping(ApiEndpoints.Scheduling.OVERRIDE)
    ResponseEntity<Void> deleteOverride(
            @Valid @NotNull @Positive @PathVariable Long doctorId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate localDate
    ) {
        scheduleOverrideService.deleteOverride(doctorId, localDate);
        return ResponseEntity.noContent().build();
    }
}
