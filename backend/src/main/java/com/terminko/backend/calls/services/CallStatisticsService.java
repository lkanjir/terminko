package com.terminko.backend.calls.services;

import com.terminko.backend.calls.entity.CallStatistics;
import com.terminko.backend.calls.repos.CallStatisticsRepository;
import com.terminko.backend.shared.exception.BusinessValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CallStatisticsService {
    private final CallStatisticsRepository  callStatisticsRepository;

    public CallStatisticsService(CallStatisticsRepository callStatisticsRepository) {
        this.callStatisticsRepository = callStatisticsRepository;
    }

    @Transactional
    public void recordCompletedCall(int durationSeconds){
        if(durationSeconds < 0)
            throw new BusinessValidationException("Call duration cannot be negative");

        var updateRows = callStatisticsRepository.addCompletedCall(durationSeconds);
        if(updateRows != 1)
            throw new IllegalStateException("Call statistics row is missing");
    }

    public double getAverageDurationSeconds() {
        var statistics = callStatisticsRepository.findById(CallStatistics.ALL_TIME_ID)
                .orElseThrow(() -> new IllegalStateException("Call statistics row is missing."));

        return statistics.averageDurationSeconds();
    }

}
