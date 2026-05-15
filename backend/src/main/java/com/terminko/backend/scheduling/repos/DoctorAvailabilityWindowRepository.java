package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.DoctorAvailabilityWindow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;

public interface DoctorAvailabilityWindowRepository extends JpaRepository<DoctorAvailabilityWindow, Long> {
    @Modifying
    @Query("""
        delete from DoctorAvailabilityWindow w 
        where w.doctor.id = :doctorId
        and w.localDate between :fromDate and :toDate
    """)
    void deleteForDoctorAndDateRange(Long doctorId, LocalDate fromDate, LocalDate toDate);
}
