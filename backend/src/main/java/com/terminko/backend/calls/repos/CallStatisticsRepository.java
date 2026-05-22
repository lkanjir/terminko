package com.terminko.backend.calls.repos;

import com.terminko.backend.calls.entity.CallStatistics;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CallStatisticsRepository extends JpaRepository<CallStatistics, Long> {
    @Modifying
    @Query(value = """
        update terminko.call_statistics
        set 
            completed_call_count = completed_call_count + 1,
            total_duration_seconds = total_duration_seconds + :durationSeconds,
            updated_at = now()
        where id = 1
        """, nativeQuery = true)
    int addCompletedCall(int durationSeconds);
}
