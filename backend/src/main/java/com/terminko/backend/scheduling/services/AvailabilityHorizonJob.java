package com.terminko.backend.scheduling.services;

import com.terminko.backend.doctors.DoctorRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AvailabilityHorizonJob {
    private final DoctorRepository doctorRepository;
    private final AvailabilityGenerationService availabilityGenerationService;

    public AvailabilityHorizonJob(DoctorRepository doctorRepository, AvailabilityGenerationService availabilityGenerationService) {
        this.doctorRepository = doctorRepository;
        this.availabilityGenerationService = availabilityGenerationService;
    }

    @Scheduled(cron = "0 15 2 * * *", zone = "Europe/Zagreb")
    public void refreshAvailabilityHorizon(){
        doctorRepository.findByIsActiveTrue()
                .forEach(doctor -> availabilityGenerationService.regenerateDefaultHorizon(doctor.getId()));
    }
}
