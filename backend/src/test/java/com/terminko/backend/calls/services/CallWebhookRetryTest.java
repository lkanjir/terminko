package com.terminko.backend.calls.services;

import com.terminko.backend.calls.dtos.ElevenLabsPostCallWebhookRequest;
import com.terminko.backend.calls.entity.Call;
import com.terminko.backend.calls.entity.CallMessage;
import com.terminko.backend.calls.entity.CallStatus;
import com.terminko.backend.calls.repos.CallMessageRepository;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CallWebhookRetryTest {
    @Test
    void identicalRetryReturnsStoredResultWithoutDuplicatingMessagesOrStatistics() {
        var calls = mock(CallRepository.class);
        var messages = mock(CallMessageRepository.class);
        var statistics = mock(CallStatisticsService.class);
        var service = new CallMessageService(calls, messages, statistics);
        var call = new Call("conv-1", null);
        ReflectionTestUtils.setField(call, "id", 5L);
        var savedMessages = new ArrayList<CallMessage>();
        when(calls.findByElevenLabsConversationIdForUpdate("conv-1")).thenReturn(Optional.of(call));
        when(messages.saveAllAndFlush(anyList())).thenAnswer(invocation -> {
            savedMessages.addAll(invocation.getArgument(0));
            return List.copyOf(savedMessages);
        });
        when(messages.findByCallIdOrderBySequenceNo(5L)).thenAnswer(ignored -> List.copyOf(savedMessages));

        var request = request();
        var first = service.completeCallWithElevenLabsWebhook(request, "a".repeat(64));
        var retry = service.completeCallWithElevenLabsWebhook(request, "a".repeat(64));

        assertEquals(CallStatus.COMPLETED, retry.call().status());
        assertEquals(first.call(), retry.call());
        assertEquals(first.messages(), retry.messages());
        assertEquals(1, savedMessages.size());
        verify(messages, times(1)).saveAllAndFlush(anyList());
        verify(statistics, times(1)).recordCompletedCall(2);

        assertThrows(ResourceAlreadyExistsException.class,
                () -> service.completeCallWithElevenLabsWebhook(request, "b".repeat(64)));
        verify(messages, times(1)).saveAllAndFlush(anyList());
        verify(statistics, times(1)).recordCompletedCall(2);
    }

    private ElevenLabsPostCallWebhookRequest request() {
        return new ElevenLabsPostCallWebhookRequest("post_call_transcription",
                new ElevenLabsPostCallWebhookRequest.Data(
                        "conv-1",
                        List.of(new ElevenLabsPostCallWebhookRequest.TranscriptTurn("user", "Hello", 0, null, null)),
                        new ElevenLabsPostCallWebhookRequest.Metadata(2),
                        new ElevenLabsPostCallWebhookRequest.Analysis("summary", "true")
                ));
    }
}
