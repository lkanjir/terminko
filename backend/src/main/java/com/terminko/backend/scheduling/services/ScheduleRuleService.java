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

    public ScheduleRuleService(DoctorRepository doctorRepository, DoctorSchedulingRuleGroupRepository groupRepository, DoctorScheduleRuleRepository ruleRepository, AvailabilityGenerationService availabilityGenerationService, SchedulingMapper mapper) {
        this.doctorRepository = doctorRepository;
        this.groupRepository = groupRepository;
        this.ruleRepository = ruleRepository;
        this.availabilityGenerationService = availabilityGenerationService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ScheduleRuleGroupResponse> getGroups(Long doctorId){
        ensureDoctor(doctorId);
        return groupRepository
                .findByDoctorIdOrderByName(doctorId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public ScheduleRuleGroupResponse createGroup(Long doctorId, ScheduleRuleGroupRequest request){
        var doctor = ensureDoctorForUpdate(doctorId);
        var group = groupRepository.save(new DoctorScheduleRuleGroup(doctor, request.name()));
        return mapper.toResponse(group);
    }

    @Transactional(readOnly = true)
    public List<ScheduleRuleResponse> getRules(Long doctorId){
        ensureDoctor(doctorId);
        return ruleRepository.findByDoctorIdOrderById(doctorId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public ScheduleRuleResponse createRule(Long doctorId, ScheduleRuleRequest request){
        var doctor = ensureDoctorForUpdate(doctorId);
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
        ensureDoctorForUpdate(doctorId);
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
        ensureDoctorForUpdate(doctorId);
        var rule = ruleRepository.findByIdAndDoctorId(ruleId, doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule rule not found: " + ruleId));
        rule.deactivate();
        ruleRepository.saveAndFlush(rule);
        availabilityGenerationService.regenerateDefaultHorizon(doctorId);
    }

    private void ensureDoctor(Long doctorId) {
        doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor nto found: " + doctorId));
    }

    private Doctor ensureDoctorForUpdate(Long doctorId) {
        return doctorRepository.findByIdForUpdate(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor nto found: " + doctorId));
    }

    private DoctorScheduleRuleGroup getGroup(Long doctorId, Long groupId) {
        if (groupId == null) {
            return null;
        }
        return groupRepository.findByIdAndDoctorId(groupId, doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule rule group not found: " + groupId));
    }

    private String normalizedRrule(ScheduleRuleRequest request) {
        return request.recurrenceType() == ScheduleRecurrenceType.RRULE ? request.rrule().trim() : null;
    }
}
