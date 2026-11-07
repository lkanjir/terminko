package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.DoctorAvailabilityWindow;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public interface DoctorAvailabilityWindowRepository extends JpaRepository<DoctorAvailabilityWindow, Long> {
    List<DoctorAvailabilityWindow> findByDoctorId(Long doctorId);

    @Modifying
    @Query("""
        delete from DoctorAvailabilityWindow w
        where w.doctor.id = :doctorId
          and w.localDate between :fromDate and :toDate
    """)
    void deleteForDoctorAndDateRange(Long doctorId, LocalDate fromDate, LocalDate toDate);

    @Query("""
        select w from DoctorAvailabilityWindow w
        where w.doctor.id = :doctorId
          and (w.localDate < :fromDate or w.localDate > :toDate)
          and w.endsAt > :from
          and w.startsAt < :to
    """)
    List<DoctorAvailabilityWindow> findPreservedOverlappingWindows(Long doctorId, LocalDate fromDate,
                                                                    LocalDate toDate, OffsetDateTime from,
                                                                    OffsetDateTime to);

    @EntityGraph(attributePaths = {"doctor", "doctor.specializations"})
    @Query("""
        select distinct w
        from DoctorAvailabilityWindow w
        join w.doctor.specializations s
        where (:doctorId is null or w.doctor.id = :doctorId)
          and (:specializationId is null or s.id = :specializationId)
          and w.doctor.isActive = true
          and w.endsAt > :from
          and w.startsAt < :to
        order by w.startsAt asc, w.doctor.fullName asc
    """)
    List<DoctorAvailabilityWindow> findCandidateWindows(Long doctorId, Long specializationId, OffsetDateTime from, OffsetDateTime to);

    @Query("""
        select count(w) > 0
        from DoctorAvailabilityWindow w
        where w.doctor.id = :doctorId
          and w.startsAt <= :startsAt
          and w.endsAt >= :endsAt
    """)
    boolean containsAppointmentRange(Long doctorId, OffsetDateTime startsAt, OffsetDateTime endsAt);

    @Query("""
        select count(distinct w.doctor.id)
        from DoctorAvailabilityWindow w
        where w.doctor.isActive = true
        and w.startsAt <= :now
        and w.endsAt > :now
    """)
    long countWorkingDoctors(OffsetDateTime now);
}
