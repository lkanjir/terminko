package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.DoctorScheduleRuleGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorSchedulingRuleGroupRepository extends JpaRepository<DoctorScheduleRuleGroup, Long> {
    List<DoctorScheduleRuleGroup> findByDoctorIdOrderByName(Long doctorId);
    Optional<DoctorScheduleRuleGroup> findByIdAndDoctorId(Long id, Long doctorId);
    Optional<DoctorScheduleRuleGroup> findByDoctorIdAndName(Long doctorId, String name);
    Optional<DoctorScheduleRuleGroup> findByDoctorIdAndNameIgnoreCase(Long doctorId, String name);
}
