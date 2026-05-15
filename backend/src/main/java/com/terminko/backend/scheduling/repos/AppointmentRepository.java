package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository  extends JpaRepository<Appointment, Long> {
    @EntityGraph(attributePaths = {"doctor", "doctor.specialization", "call"})
    @Query("""
        select a
        from Appointment a
        where a.id = :id
    """)
    Optional<Appointment> findByIdWithRelations(Long id);

    Optional<Appointment> findByIdempotencyKey(String idempotencyKey);

    @EntityGraph(attributePaths = {"doctor", "doctor.specialization", "call"})
    @Query("""
        select a
        from Appointment a
        where (:doctorId is null or a.doctor.id = :doctorId)
          and (:status is null or a.status = :status)
          and a.endsAt > :from
          and a.startsAt < :to
        order by a.startsAt asc
    """)
    List<Appointment> findForQuery(Long doctorId, AppointmentStatus status, OffsetDateTime from, OffsetDateTime to);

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
        select count(a) > 0
        from Appointment a
        where a.doctor.id = :doctorId
          and a.status in :statuses
          and a.endsAt > :startsAt
          and a.startsAt < :endsAt
    """)
    boolean hasBlockingOverlap(Long doctorId, Collection<AppointmentStatus> statuses, OffsetDateTime startsAt, OffsetDateTime endsAt);
}
