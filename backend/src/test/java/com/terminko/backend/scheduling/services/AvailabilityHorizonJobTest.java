package com.terminko.backend.scheduling.services;

import com.terminko.backend.doctors.Doctor;
import com.terminko.backend.doctors.DoctorRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AvailabilityHorizonJobTest {
    @Test
    void oneDoctorFailureDoesNotSkipLaterDoctors() {
        var doctors = mock(DoctorRepository.class);
        var generation = mock(AvailabilityGenerationService.class);
        var first = mock(Doctor.class);
        var second = mock(Doctor.class);
        when(first.getId()).thenReturn(1L);
        when(second.getId()).thenReturn(2L);
        when(doctors.findByIsActiveTrue()).thenReturn(List.of(first, second));
        doThrow(new IllegalStateException("invalid schedule"))
                .when(generation).regenerateDefaultHorizon(1L);

        assertThatThrownBy(() -> new AvailabilityHorizonJob(doctors, generation)
                .refreshAvailabilityHorizon())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("1");
        verify(generation).regenerateDefaultHorizon(2L);
    }
}
