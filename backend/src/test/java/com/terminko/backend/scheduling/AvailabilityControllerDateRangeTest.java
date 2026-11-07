package com.terminko.backend.scheduling;

import com.terminko.backend.scheduling.services.AvailabilityQueryService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class AvailabilityControllerDateRangeTest {
    @Test
    void dateSelectorUsesLocalMidnightsAcrossDaylightSavingChanges() {
        var queryService = mock(AvailabilityQueryService.class);
        var controller = new AvailabilityController(queryService, Clock.systemUTC());

        controller.getAvailableDoctors(null, null, null, null,
                LocalDate.of(2026, 3, 29), null, null);
        controller.getAvailableDoctors(null, null, null, null,
                LocalDate.of(2026, 10, 25), null, null);

        var starts = ArgumentCaptor.forClass(OffsetDateTime.class);
        var ends = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(queryService, times(2)).getAvailableDoctors(isNull(), starts.capture(), ends.capture(),
                isNull(), isNull());
        assertThat(Duration.between(starts.getAllValues().get(0), ends.getAllValues().get(0)))
                .isEqualTo(Duration.ofHours(23));
        assertThat(Duration.between(starts.getAllValues().get(1), ends.getAllValues().get(1)))
                .isEqualTo(Duration.ofHours(25));
    }
}
