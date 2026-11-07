package com.terminko.backend.calls.services;

import com.terminko.backend.calls.dtos.CallCreateRequest;
import com.terminko.backend.calls.dtos.CallResponse;
import com.terminko.backend.calls.dtos.CallStatusUpdateRequest;
import com.terminko.backend.calls.entity.Call;
import com.terminko.backend.calls.entity.CallStatus;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.shared.PageResponse;
import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

@Service
public class CallService {
    private final CallRepository callRepository;
    private final CallStatisticsService callStatisticsService;

    public CallService(CallRepository callRepository, CallStatisticsService callStatisticsService) {
        this.callRepository = callRepository;
        this.callStatisticsService = callStatisticsService;
    }

    @Transactional
    public CallResponse createCall(CallCreateRequest request) {
        var elevenLabsConversationId = request.elevenLabsConversationId().trim();

        if (callRepository.existsByElevenLabsConversationId(elevenLabsConversationId)) {
            throw new ResourceAlreadyExistsException(
                "Call with this id already exists: " + elevenLabsConversationId
            );
        }

        var call = callRepository.saveAndFlush(
            new Call(elevenLabsConversationId, request.callerPhone())
        );

        return CallResponse.from(call);
    }

    public CallResponse getCallById(Long id) {
        return callRepository.findById(id).map(CallResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found: " + id));
    }

    @Transactional
    public CallResponse finishUnsuccessfulCall(Long id, CallStatusUpdateRequest request) {
        if (request.status() != CallStatus.FAILED && request.status() != CallStatus.MISSED)
            throw new BusinessValidationException(
                    "Only FAILED or MISSED calls can be finished without a transcript");

        var call = callRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found: " + id));
        var summary = normalize(request.summary());
        var outcome = normalize(request.outcome());
        var endedAt = roundToDatabasePrecision(request.endedAt());

        if (call.getStatus() == request.status()) {
            if (sameInstant(call.getEndedAt(), endedAt)
                    && Objects.equals(call.getDurationSeconds(), request.durationSeconds())
                    && Objects.equals(call.getSummary(), summary)
                    && Objects.equals(call.getOutcome(), outcome))
                return CallResponse.from(call);
            throw new ResourceAlreadyExistsException("Call was already finished with different details");
        }

        call.finishUnsuccessful(request.status(), endedAt, request.durationSeconds(), summary, outcome);
        return CallResponse.from(callRepository.saveAndFlush(call));
    }

    private static boolean sameInstant(OffsetDateTime first, OffsetDateTime second) {
        return first != null && second != null
                && roundToDatabasePrecision(first).toInstant()
                .equals(roundToDatabasePrecision(second).toInstant());
    }

    private static OffsetDateTime roundToDatabasePrecision(OffsetDateTime value) {
        // PostgreSQL TIMESTAMPTZ rounds, rather than truncates, to microseconds.
        return value.plusNanos(500).truncatedTo(ChronoUnit.MICROS);
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public PageResponse<CallResponse> getAllCalls(Pageable pageable) {
        var page = callRepository.findAll(pageable).map(CallResponse::from);
        return PageResponse.from(page);
    }

    public Long getCount() {
        return callRepository.count();
    }

    public Double getAverageDuration() {
        return callStatisticsService.getAverageDurationSeconds();
    }

}
