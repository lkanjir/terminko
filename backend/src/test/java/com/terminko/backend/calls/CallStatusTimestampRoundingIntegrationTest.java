package com.terminko.backend.calls;

import com.terminko.backend.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
import com.terminko.backend.calls.dtos.CallCreateRequest;
import com.terminko.backend.calls.dtos.CallStatusUpdateRequest;
import com.terminko.backend.calls.entity.CallStatus;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.calls.services.CallService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Import(PostgresTestConfiguration.class)
@SpringBootTest
class CallStatusTimestampRoundingIntegrationTest {
    @Autowired CallService callService;
    @Autowired CallRepository calls;

    private final List<Long> callIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        callIds.forEach(calls::deleteById);
    }

    @Test
    void identicalFailedAndMissedRequestsRemainIdempotentAfterDatabaseReload() {
        for (var status : List.of(CallStatus.FAILED, CallStatus.MISSED)) {
            var created = callService.createCall(new CallCreateRequest(UUID.randomUUID().toString(), null));
            callIds.add(created.id());
            var endedAt = created.startedAt().plusSeconds(30).withNano(123_456_789);
            var request = new CallStatusUpdateRequest(status, endedAt, 30, "short call", "no booking");

            callService.finishUnsuccessfulCall(created.id(), request);
            var persisted = calls.findById(created.id()).orElseThrow();
            assertThat(persisted.getEndedAt().getNano()).isEqualTo(123_457_000);

            var repeated = callService.finishUnsuccessfulCall(created.id(), request);
            assertThat(repeated.status()).isEqualTo(status);
            assertThat(repeated.endedAt().toInstant()).isEqualTo(persisted.getEndedAt().toInstant());
        }
    }
}
