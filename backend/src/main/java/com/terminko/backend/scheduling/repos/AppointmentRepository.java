package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository  extends JpaRepository<Appointment, Long> {
    @EntityGraph(attributePaths = {"doctor", "doctor.specializations", "call"})
    @Query("""
        select a
        from Appointment a
        where a.id = :id
    """)
    Optional<Appointment> findByIdWithRelations(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id")
    Optional<Appointment> findByIdForUpdate(Long id);

    Optional<Appointment> findByIdempotencyKey(String idempotencyKey);

    @EntityGraph(attributePaths = {"doctor", "doctor.specializations", "call"})
    @Query("""
        select a
        from Appointment a
        where a.doctor.id = :doctorId
          and a.status = :status
          and a.endsAt > :from
          and a.startsAt < :to
        order by a.startsAt asc
    """)
    List<Appointment> findForDoctorAndStatus(Long doctorId, AppointmentStatus status, OffsetDateTime from, OffsetDateTime to);

    @EntityGraph(attributePaths = {"doctor", "doctor.specializations", "call"})
    @Query("""
        select a
        from Appointment a
        where a.doctor.id = :doctorId
          and a.endsAt > :from
          and a.startsAt < :to
        order by a.startsAt asc
    """)
    List<Appointment> findForDoctor(Long doctorId, OffsetDateTime from, OffsetDateTime to);

    @EntityGraph(attributePaths = {"doctor", "doctor.specializations", "call"})
    @Query("""
        select a
        from Appointment a
        where a.status = :status
          and a.endsAt > :from
          and a.startsAt < :to
        order by a.startsAt asc
    """)
    List<Appointment> findForStatus(AppointmentStatus status, OffsetDateTime from, OffsetDateTime to);

    @EntityGraph(attributePaths = {"doctor", "doctor.specializations", "call"})
    @Query("""
        select a
        from Appointment a
        where a.endsAt > :from
          and a.startsAt < :to
        order by a.startsAt asc
    """)
    List<Appointment> findForRange(OffsetDateTime from, OffsetDateTime to);

    @Query("""
        select a
        from Appointment a
        where a.doctor.id in :doctorIds
          and a.status in :statuses
          and a.endsAt > :from
          and a.startsAt < :to
        order by a.startsAt asc
    """)
    List<Appointment> findBlockingAppointments(Collection<Long> doctorIds, Collection<AppointmentStatus> statuses, OffsetDateTime from, OffsetDateTime to);

    @Query("""
        select a
        from Appointment a
        where a.doctor.id = :doctorId
          and a.status in :statuses
          and a.localDate between :fromDate and :toDate
          and a.endsAt > :now
    """)
    List<Appointment> findFutureBlockingAppointmentsForDoctor(Long doctorId, Collection<AppointmentStatus> statuses,
                                                               LocalDate fromDate, LocalDate toDate, OffsetDateTime now);

    @Query("""
        select count(a) > 0
        from Appointment a
        where a.doctor.id = :doctorId
          and a.status in :statuses
          and a.endsAt > :startsAt
          and a.startsAt < :endsAt
    """)
    boolean hasBlockingOverlap(Long doctorId, Collection<AppointmentStatus> statuses, OffsetDateTime startsAt, OffsetDateTime endsAt);

    @Query("""
        select count(a) > 0
        from Appointment a
        where a.id <> :appointmentId
          and a.doctor.id = :doctorId
          and a.status in :statuses
          and a.endsAt > :startsAt
          and a.startsAt < :endsAt
    """)
    boolean hasBlockingOverlapExcluding(Long appointmentId, Long doctorId, Collection<AppointmentStatus> statuses,
                                        OffsetDateTime startsAt, OffsetDateTime endsAt);

    @Query("""
        select count(a) > 0
        from Appointment a
        where a.doctor.id = :doctorId
          and a.status in :statuses
          and a.endsAt > :now
    """)
    boolean hasFutureBlockingAppointment(Long doctorId, Collection<AppointmentStatus> statuses, OffsetDateTime now);
}
