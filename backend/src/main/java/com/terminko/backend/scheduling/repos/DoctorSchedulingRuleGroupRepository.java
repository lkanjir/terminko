package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.DoctorScheduleRuleGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorSchedulingRuleGroupRepository extends JpaRepository<DoctorScheduleRuleGroup, Long> {
    List<DoctorScheduleRuleGroup> findByDoctorIdOrderByName(Long doctorId);
    Optional<DoctorScheduleRuleGroup> findByIdAndDoctorId(Long id, Long doctorId);
    Optional<DoctorScheduleRuleGroup> findFirstByDoctorIdAndNameOrderByIdAsc(Long doctorId, String name);
    boolean existsByDoctorIdAndNameIgnoreCase(Long doctorId, String name);
    boolean existsByDoctorIdAndNameIgnoreCaseAndIdNot(Long doctorId, String name, Long id);
}
