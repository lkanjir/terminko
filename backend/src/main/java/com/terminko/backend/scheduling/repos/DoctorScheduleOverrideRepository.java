package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.DoctorScheduleOverride;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DoctorScheduleOverrideRepository extends JpaRepository<DoctorScheduleOverride, Long> {
    @EntityGraph(attributePaths = "windows")
    List<DoctorScheduleOverride> findByDoctorIdAndLocalDateBetween(Long doctorId, LocalDate from, LocalDate to);

    @EntityGraph(attributePaths = "windows")
    Optional<DoctorScheduleOverride> findByDoctorIdAndLocalDate(Long doctorId, LocalDate localDate);

}
