package com.terminko.backend.calls.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "call_statistics", schema = "terminko")
public class CallStatistics {
    public static final Long ALL_TIME_ID = 1L;

    @Id
    private Long id = ALL_TIME_ID;

    @Column(name = "completed_call_count", nullable = false)
    private long completedCallCount;

    @Column(name = "total_duration_seconds", nullable = false)
    private long totalDurationSeconds;

    public double averageDurationSeconds() {
        return completedCallCount == 0 ? 0.0 : (double) totalDurationSeconds / completedCallCount;
    }
}