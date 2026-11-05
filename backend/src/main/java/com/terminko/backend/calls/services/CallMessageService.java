package com.terminko.backend.calls.services;

import com.terminko.backend.calls.dtos.CallMessageResponse;
import com.terminko.backend.calls.dtos.CallResponse;
import com.terminko.backend.calls.dtos.CallTranscriptCompleteRequest;
import com.terminko.backend.calls.dtos.CallTranscriptCompleteResponse;
import com.terminko.backend.calls.dtos.ElevenLabsPostCallWebhookRequest;
import com.terminko.backend.calls.dtos.TranscriptMessageRequest;
import com.terminko.backend.calls.entity.Call;
import com.terminko.backend.calls.entity.CallMessage;
import com.terminko.backend.calls.entity.CallMessageSpeaker;
import com.terminko.backend.calls.entity.CallStatus;
import com.terminko.backend.calls.repos.CallMessageRepository;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class CallMessageService {
    private final CallRepository callRepository;
    private final CallMessageRepository callMessageRepository;
    private final CallStatisticsService callStatisticsService;

    public CallMessageService(
            CallRepository callRepository,
            CallMessageRepository callMessageRepository,
            CallStatisticsService callStatisticsService
    ) {
        this.callRepository = callRepository;
        this.callMessageRepository = callMessageRepository;
        this.callStatisticsService = callStatisticsService;
    }

    @Transactional
    public CallTranscriptCompleteResponse completeCallWithTranscript(Long callId, CallTranscriptCompleteRequest request) {
        var call = callRepository.findByIdForUpdate(callId)
            .orElseThrow(() -> new ResourceNotFoundException("Call not found: " + callId));

        return completeCallWithTranscript(call, request);
    }

    @Transactional
    public CallTranscriptCompleteResponse completeCallWithElevenLabsWebhook(ElevenLabsPostCallWebhookRequest request, String payloadHash) {
        if (payloadHash == null || !payloadHash.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("A verified webhook payload hash is required.");
        }
        if (!"post_call_transcription".equals(request.type())) {
            throw new BusinessValidationException("Unsupported ElevenLabs webhook type: " + request.type());
        }

        var data = request.data();
        var conversationId = data.conversationId().trim();
        var call = callRepository.findByElevenLabsConversationIdForUpdate(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found: " + conversationId));

        if (call.getStatus() == CallStatus.COMPLETED) {
            if (!Objects.equals(call.getWebhookPayloadSha256(), payloadHash)) {
                throw new ResourceAlreadyExistsException("Call already completed with a different webhook payload.");
            }
            return new CallTranscriptCompleteResponse(
                    CallResponse.from(call),
                    callMessageRepository.findByCallIdOrderBySequenceNo(call.getId()).stream()
                            .map(CallMessageResponse::from)
                            .toList()
            );
        }

        var response = completeCallWithTranscript(call, toCompleteRequest(call, request));
        call.recordWebhookPayloadSha256(payloadHash);
        return response;
    }

    private CallTranscriptCompleteRequest toCompleteRequest(Call call, ElevenLabsPostCallWebhookRequest request) {
        var data = request.data();
        var endedAt = OffsetDateTime.now();
        var durationSeconds = data.metadata() != null && data.metadata().callDurationSecs() != null
                ? data.metadata().callDurationSecs()
                : Math.max(1, (int) java.time.Duration.between(call.getStartedAt(), endedAt).toSeconds());
        var summary = data.analysis() != null && hasText(data.analysis().transcriptSummary())
                ? data.analysis().transcriptSummary().trim()
                : "No summary provided";
        var outcome = data.analysis() != null && hasText(data.analysis().callSuccessful())
                ? data.analysis().callSuccessful().trim()
                : "unknown";
        var transcript = data.transcript()
                .stream()
                .filter(turn -> hasText(turn.message()))
                .map(turn -> new TranscriptMessageRequest(
                        toSpeaker(turn.role()),
                        turn.message().trim(),
                        toOccurredAt(call, turn.timeInCallSecs())
                ))
                .toList();
        if (transcript.isEmpty()) {
            throw new BusinessValidationException("Transcript cannot be empty");
        }

        return new CallTranscriptCompleteRequest(
                endedAt,
                durationSeconds,
                summary,
                outcome,
                transcript
        );
    }

    private static OffsetDateTime toOccurredAt(Call call, Integer timeInCallSecs) {
        if (call.getStartedAt() == null || timeInCallSecs == null || timeInCallSecs < 0) {
            return null;
        }

        return call.getStartedAt().plusSeconds(timeInCallSecs);
    }

    private static CallMessageSpeaker toSpeaker(String role) {
        if (!hasText(role)) {
            return CallMessageSpeaker.SYSTEM;
        }

        return switch (role.trim().toLowerCase()) {
            case "agent" -> CallMessageSpeaker.AGENT;
            case "user" -> CallMessageSpeaker.CALLER;
            default -> CallMessageSpeaker.SYSTEM;
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private CallTranscriptCompleteResponse completeCallWithTranscript(Call call, CallTranscriptCompleteRequest request) {
        if (call.getStatus() != CallStatus.IN_PROGRESS) {
            throw new ResourceAlreadyExistsException("Call is already finished with status " + call.getStatus());
        }

        var nextSequenceNo = callMessageRepository.findMaxSequenceNo(call.getId()) + 1;
        var now = OffsetDateTime.now();
        var callMessages = new ArrayList<CallMessage>();

        for (var transcriptMessage : request.transcript()) {
            var occurredAt = transcriptMessage.occurredAt() != null ? transcriptMessage.occurredAt() : now;
            callMessages.add(new CallMessage(
                    call,
                    nextSequenceNo++,
                    transcriptMessage.speaker(),
                    transcriptMessage.textContent().trim(),
                    occurredAt
            ));
        }

        var savedMessages = callMessageRepository.saveAllAndFlush(callMessages)
                .stream()
                .map(CallMessageResponse::from)
                .toList();

        call.complete(
                request.endedAt(),
                request.durationSeconds(),
                request.summary(),
                request.outcome()
        );
        callStatisticsService.recordCompletedCall(call.getDurationSeconds());

        return new CallTranscriptCompleteResponse(CallResponse.from(call), savedMessages);
    }

    public List<CallMessageResponse> getMessages(Long callId) {
        if (!callRepository.existsById(callId)) {
            throw new ResourceNotFoundException("Call not found: " + callId);
        }

        return callMessageRepository.findByCallIdOrderBySequenceNo(callId)
                .stream()
                .map(CallMessageResponse::from)
                .toList();
    }
}
