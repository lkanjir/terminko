package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.DoctorScheduleRule;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorScheduleRuleRepository extends JpaRepository<DoctorScheduleRule, Long> {
    @EntityGraph(attributePaths = {"dates", "group"})
    List<DoctorScheduleRule> findByDoctorIdAndActiveTrueOrderById(Long doctorId);

    @EntityGraph(attributePaths = {"dates", "group"})
    List<DoctorScheduleRule> findByDoctorIdOrderById(Long doctorId);

    @EntityGraph(attributePaths = {"dates", "group"})
    Optional<DoctorScheduleRule> findByIdAndDoctorId(Long id, Long doctorId);

    @EntityGraph(attributePaths = {"dates", "group"})
    Optional<DoctorScheduleRule> findByDoctorIdAndNameAndActiveTrue(Long doctorId, String name);

    List<DoctorScheduleRule> findByDoctorIdAndGroupId(Long doctorId, Long groupId);
}
