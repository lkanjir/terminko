package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.DoctorScheduleRuleGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DoctorSchedulingGroupRepository extends JpaRepository<DoctorScheduleRuleGroup, Long> {
    List<DoctorScheduleRuleGroup> findByDoctorIdOrderByName(Long doctorId);
}
