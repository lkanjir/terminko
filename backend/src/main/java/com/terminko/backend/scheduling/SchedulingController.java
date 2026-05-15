package com.terminko.backend.scheduling;

import com.terminko.backend.scheduling.dtos.ScheduleRuleGroupRequest;
import com.terminko.backend.scheduling.dtos.ScheduleRuleGroupResponse;
import com.terminko.backend.scheduling.dtos.ScheduleRuleRequest;
import com.terminko.backend.scheduling.dtos.ScheduleRuleResponse;
import com.terminko.backend.scheduling.services.ScheduleRuleService;
import com.terminko.backend.shared.ApiEndpoints;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class SchedulingController {
    private final ScheduleRuleService scheduleRuleService;

    public SchedulingController(ScheduleRuleService scheduleRuleService) {
        this.scheduleRuleService = scheduleRuleService;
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
}
