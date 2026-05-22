package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.DoctorScheduleOverride;
import com.terminko.backend.scheduling.entity.ScheduleOverrideMode;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DoctorScheduleOverrideRepository extends JpaRepository<DoctorScheduleOverride, Long> {
    @EntityGraph(attributePaths = "windows")
    List<DoctorScheduleOverride> findByDoctorIdAndLocalDateBetween(Long doctorId, LocalDate from, LocalDate to);

    @EntityGraph(attributePaths = "windows")
    Optional<DoctorScheduleOverride> findByDoctorIdAndLocalDate(Long doctorId, LocalDate localDate);

    @Query("""
       select count(distinct o.doctor.id)
       from DoctorScheduleOverride o
       where o.doctor.isActive = true
       and o.localDate = :localDate
       and o.mode = :mode
    """)
    long countDoctorsOnLeave(LocalDate localDate, ScheduleOverrideMode mode);

}
