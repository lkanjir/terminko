package com.terminko.backend.scheduling.repos;

import com.terminko.backend.scheduling.entity.Appointment;
import com.terminko.backend.scheduling.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;

public interface AppointmentRepository  extends JpaRepository<Appointment, Long> {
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
}
