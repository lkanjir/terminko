package com.terminko.backend.calls;

import com.terminko.backend.calls.dtos.CallStatusUpdateRequest;
import com.terminko.backend.calls.dtos.CallTranscriptCompleteRequest;
import com.terminko.backend.calls.dtos.TranscriptMessageRequest;
import com.terminko.backend.calls.entity.Call;
import com.terminko.backend.calls.entity.CallMessageSpeaker;
import com.terminko.backend.calls.entity.CallStatus;
import com.terminko.backend.calls.repos.CallMessageRepository;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.calls.services.CallMessageService;
import com.terminko.backend.calls.services.CallService;
import com.terminko.backend.calls.services.CallStatisticsService;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CallLifecycleTest {
    private CallRepository callRepository;
    private CallStatisticsService statisticsService;
    private CallService callService;
    private Call call;

    @BeforeEach
    void setUp() {
        callRepository = mock(CallRepository.class);
        statisticsService = mock(CallStatisticsService.class);
        callService = new CallService(callRepository, statisticsService);
        call = new Call("conversation-1", "+385911234567");
        when(callRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(call));
        when(callRepository.saveAndFlush(call)).thenReturn(call);
    }

    @Test
    void finishesFailedCallAndDoesNotCountItAsCompleted() {
        var endedAt = call.getStartedAt().plusSeconds(30);
        var response = callService.finishUnsuccessfulCall(1L,
                new CallStatusUpdateRequest(CallStatus.FAILED, endedAt, 30, "  interrupted  ", "  error  "));

        assertEquals(CallStatus.FAILED, response.status());
        assertEquals(endedAt.plusNanos(500).truncatedTo(ChronoUnit.MICROS), response.endedAt());
        assertEquals(30, response.durationSeconds());
        assertEquals("interrupted", response.summary());
        assertEquals("error", response.outcome());
        verify(callRepository).saveAndFlush(call);
        verifyNoInteractions(statisticsService);
    }

    @Test
    void repeatedIdenticalMissedCallUpdateIsIdempotent() {
        var endedAt = call.getStartedAt().plusSeconds(10);
        var request = new CallStatusUpdateRequest(CallStatus.MISSED, endedAt, 0, null, "no answer");

        callService.finishUnsuccessfulCall(1L, request);
        var repeated = callService.finishUnsuccessfulCall(1L, request);

        assertEquals(CallStatus.MISSED, repeated.status());
        verify(callRepository, times(1)).saveAndFlush(call);
    }

    @Test
    void conflictingRepeatDoesNotOverwriteFinishedCall() {
        var endedAt = call.getStartedAt().plusSeconds(10);
        callService.finishUnsuccessfulCall(1L,
                new CallStatusUpdateRequest(CallStatus.MISSED, endedAt, 0, null, "no answer"));

        assertThrows(ResourceAlreadyExistsException.class, () -> callService.finishUnsuccessfulCall(1L,
                new CallStatusUpdateRequest(CallStatus.MISSED, endedAt, 0, null, "busy")));
        assertEquals("no answer", call.getOutcome());
        verify(callRepository, times(1)).saveAndFlush(call);
    }

    @Test
    void rejectsInvalidTargetAndEndBeforeStart() {
        assertThrows(BusinessValidationException.class, () -> callService.finishUnsuccessfulCall(1L,
                new CallStatusUpdateRequest(CallStatus.COMPLETED, call.getStartedAt().plusSeconds(1), 1, null, null)));
        assertThrows(BusinessValidationException.class, () -> callService.finishUnsuccessfulCall(1L,
                new CallStatusUpdateRequest(CallStatus.FAILED, call.getStartedAt().minusSeconds(1), 0, null, null)));
        assertEquals(CallStatus.IN_PROGRESS, call.getStatus());
        verify(callRepository, never()).saveAndFlush(call);
    }

    @Test
    void rejectsChangingFailureToMissedAndLateTranscript() {
        var endedAt = call.getStartedAt().plusSeconds(10);
        callService.finishUnsuccessfulCall(1L,
                new CallStatusUpdateRequest(CallStatus.FAILED, endedAt, 10, null, "error"));

        assertThrows(ResourceAlreadyExistsException.class, () -> callService.finishUnsuccessfulCall(1L,
                new CallStatusUpdateRequest(CallStatus.MISSED, endedAt, 10, null, "error")));

        var messageRepository = mock(CallMessageRepository.class);
        var messageService = new CallMessageService(callRepository, messageRepository, statisticsService);
        var transcript = new CallTranscriptCompleteRequest(
                endedAt,
                10,
                "summary",
                "success",
                List.of(new TranscriptMessageRequest(CallMessageSpeaker.AGENT, "hello", OffsetDateTime.now()))
        );
        assertThrows(ResourceAlreadyExistsException.class, () -> messageService.completeCallWithTranscript(1L, transcript));
        verifyNoInteractions(messageRepository);
    }
}
