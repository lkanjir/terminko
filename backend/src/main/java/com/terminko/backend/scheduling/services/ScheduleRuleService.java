package com.terminko.backend.scheduling.services;

import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import com.terminko.backend.scheduling.dtos.ScheduleRuleGroupRequest;
import com.terminko.backend.scheduling.dtos.ScheduleRuleGroupResponse;
import com.terminko.backend.scheduling.entity.DoctorScheduleRuleGroup;
import com.terminko.backend.scheduling.repos.DoctorSchedulingGroupRepository;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ScheduleRuleService {
    private final DoctorRepository doctorRepository;
    private final DoctorSchedulingGroupRepository groupRepository;
    private final SchedulingMapper mapper;

    public ScheduleRuleService(DoctorRepository doctorRepository, DoctorSchedulingGroupRepository groupRepository, SchedulingMapper mapper) {
        this.doctorRepository = doctorRepository;
        this.groupRepository = groupRepository;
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

    private void ensureDoctor(Long doctorId) {
        doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor nto found: " + doctorId));
    }

    private Doctor ensureDoctorForUpdate(Long doctorId) {
        return doctorRepository.findByIdForUpdate(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor nto found: " + doctorId));
    }
}
