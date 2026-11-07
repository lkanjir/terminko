package com.terminko.backend.scheduling.services;

import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.ScheduleRuleGroupRequest;
import com.terminko.backend.scheduling.dtos.ScheduleRuleGroupResponse;
import com.terminko.backend.scheduling.dtos.ScheduleRuleRequest;
import com.terminko.backend.scheduling.dtos.ScheduleRuleResponse;
import com.terminko.backend.scheduling.entity.DoctorScheduleRule;
import com.terminko.backend.scheduling.entity.DoctorScheduleRuleGroup;
import com.terminko.backend.scheduling.entity.ScheduleRecurrenceType;
import com.terminko.backend.scheduling.repos.DoctorScheduleRuleRepository;
import com.terminko.backend.scheduling.repos.DoctorSchedulingRuleGroupRepository;
import com.terminko.backend.shared.Ensurer;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ScheduleRuleService {
    private final DoctorRepository doctorRepository;
    private final DoctorSchedulingRuleGroupRepository groupRepository;
    private final DoctorScheduleRuleRepository ruleRepository;
    private final AvailabilityGenerationService availabilityGenerationService;
    private final SchedulingMapper mapper;
    private final Ensurer ensurer;

    public ScheduleRuleService(DoctorRepository doctorRepository, DoctorSchedulingRuleGroupRepository groupRepository, DoctorScheduleRuleRepository ruleRepository, AvailabilityGenerationService availabilityGenerationService, SchedulingMapper mapper, Ensurer ensurer) {
        this.doctorRepository = doctorRepository;
        this.groupRepository = groupRepository;
        this.ruleRepository = ruleRepository;
        this.availabilityGenerationService = availabilityGenerationService;
        this.mapper = mapper;
        this.ensurer = ensurer;
    }

    @Transactional(readOnly = true)
    public List<ScheduleRuleGroupResponse> getGroups(Long doctorId){
        ensurer.ensureDoctor(doctorId);
        return groupRepository
                .findByDoctorIdOrderByName(doctorId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public ScheduleRuleGroupResponse createGroup(Long doctorId, ScheduleRuleGroupRequest request){
        var doctor = ensurer.ensureDoctorForUpdate(doctorId);
        var name = normalizeGroupName(request.name());
        ensureGroupNameAvailable(doctorId, null, name);
        var group = groupRepository.saveAndFlush(new DoctorScheduleRuleGroup(doctor, name));
        return mapper.toResponse(group);
    }

    @Transactional
    public ScheduleRuleGroupResponse updateGroup(Long doctorId, Long groupId, ScheduleRuleGroupRequest request) {
        ensurer.ensureDoctorForUpdate(doctorId);
        var group = getGroup(doctorId, groupId);
        var name = normalizeGroupName(request.name());
        ensureGroupNameAvailable(doctorId, groupId, name);
        group.update(name);
        return mapper.toResponse(groupRepository.saveAndFlush(group));
    }

    @Transactional
    public void deleteGroup(Long doctorId, Long groupId) {
        ensurer.ensureDoctorForUpdate(doctorId);
        var group = getGroup(doctorId, groupId);
        // Rules remain active and ungrouped, matching the database's ON DELETE SET NULL relation.
        ruleRepository.findByDoctorIdAndGroupId(doctorId, groupId)
                .forEach(DoctorScheduleRule::clearGroup);
        ruleRepository.flush();
        groupRepository.delete(group);
        groupRepository.flush();
    }

    @Transactional(readOnly = true)
    public List<ScheduleRuleResponse> getRules(Long doctorId){
        ensurer.ensureDoctor(doctorId);
        return ruleRepository.findByDoctorIdOrderById(doctorId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public ScheduleRuleResponse createRule(Long doctorId, ScheduleRuleRequest request){
        var doctor = ensurer.ensureDoctorForUpdate(doctorId);
        SchedulingValidation.validateRule(request);
        var group = getGroup(doctorId, request.groupId());

        var rule = new DoctorScheduleRule(
                doctor,
                group,
                request.name(),
                request.recurrenceType(),
                request.dtstartDate(),
                request.untilDate(),
                normalizedRrule(request),
                request.startTime(),
                request.endTime(),
                request.endsNextDay()
        );

        rule.replaceDates(request.recurrenceType() == ScheduleRecurrenceType.DATES ? request.dates() : List.of());

        var saved = ruleRepository.saveAndFlush(rule);
        availabilityGenerationService.regenerateDefaultHorizon(doctorId);
        return mapper.toResponse(saved);
    }

    @Transactional
    public ScheduleRuleResponse updateRule(Long doctorId, Long ruleId, ScheduleRuleRequest request) {
        ensurer.ensureDoctorForUpdate(doctorId);
        SchedulingValidation.validateRule(request);
        var rule = ruleRepository.findByIdAndDoctorId(ruleId, doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule rule not found: " + ruleId));
        var group = getGroup(doctorId, request.groupId());

        rule.update(
                group,
                request.name(),
                request.recurrenceType(),
                request.dtstartDate(),
                request.untilDate(),
                normalizedRrule(request),
                request.startTime(),
                request.endTime(),
                request.endsNextDay()
        );
        rule.replaceDates(request.recurrenceType() == ScheduleRecurrenceType.DATES ? request.dates() : List.of());

        var saved = ruleRepository.saveAndFlush(rule);
        availabilityGenerationService.regenerateDefaultHorizon(doctorId);
        return mapper.toResponse(saved);
    }

    @Transactional
    public void deleteRule(Long doctorId, Long ruleId) {
        ensurer.ensureDoctorForUpdate(doctorId);
        var rule = ruleRepository.findByIdAndDoctorId(ruleId, doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule rule not found: " + ruleId));
        rule.deactivate();
        ruleRepository.saveAndFlush(rule);
        availabilityGenerationService.regenerateDefaultHorizon(doctorId);
    }

    private DoctorScheduleRuleGroup getGroup(Long doctorId, Long groupId) {
        if (groupId == null) {
            return null;
        }
        return groupRepository.findByIdAndDoctorId(groupId, doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule rule group not found: " + groupId));
    }

    private String normalizeGroupName(String value) {
        if (value == null || value.isBlank() || value.trim().length() > 200)
            throw new BusinessValidationException("Schedule rule group name must contain 1 to 200 characters.");
        return value.trim();
    }

    private void ensureGroupNameAvailable(Long doctorId, Long currentGroupId, String name) {
        boolean exists = currentGroupId == null
                ? groupRepository.existsByDoctorIdAndNameIgnoreCase(doctorId, name)
                : groupRepository.existsByDoctorIdAndNameIgnoreCaseAndIdNot(doctorId, name, currentGroupId);
        if (exists)
            throw new ResourceAlreadyExistsException("Schedule rule group name already exists: " + name);
    }

    private String normalizedRrule(ScheduleRuleRequest request) {
        return request.recurrenceType() == ScheduleRecurrenceType.RRULE ? request.rrule().trim() : null;
    }
}
