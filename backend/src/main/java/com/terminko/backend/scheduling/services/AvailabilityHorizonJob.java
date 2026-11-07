package com.terminko.backend.scheduling.services;

import com.terminko.backend.doctors.DoctorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class AvailabilityHorizonJob {
    private static final Logger log = LoggerFactory.getLogger(AvailabilityHorizonJob.class);

    private final DoctorRepository doctorRepository;
    private final AvailabilityGenerationService availabilityGenerationService;

    public AvailabilityHorizonJob(DoctorRepository doctorRepository, AvailabilityGenerationService availabilityGenerationService) {
        this.doctorRepository = doctorRepository;
        this.availabilityGenerationService = availabilityGenerationService;
    }

    @Scheduled(cron = "0 15 4 * * *", zone = "Europe/Zagreb")
    public void refreshAvailabilityHorizon(){
        var failedDoctorIds = new ArrayList<Long>();
        for (var doctor : doctorRepository.findByIsActiveTrue()) {
            try {
                availabilityGenerationService.regenerateDefaultHorizon(doctor.getId());
            } catch (RuntimeException ex) {
                failedDoctorIds.add(doctor.getId());
                log.error("Availability horizon regeneration failed for doctor {}", doctor.getId(), ex);
            }
        }
        if (!failedDoctorIds.isEmpty()) {
            throw new IllegalStateException("Availability horizon regeneration failed for doctors: " + failedDoctorIds);
        }
    }
}
