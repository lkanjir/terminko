package com.terminko.backend.calls.services;

import com.terminko.backend.calls.dtos.CallMessageCreateRequest;
import com.terminko.backend.calls.dtos.CallMessageResponse;
import com.terminko.backend.calls.entity.CallMessage;
import com.terminko.backend.calls.repos.CallMessageRepository;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class CallMessageService {
    private final CallRepository callRepository;
    private final CallMessageRepository callMessageRepository;

    public CallMessageService(CallRepository callRepository, CallMessageRepository callMessageRepository) {
        this.callRepository = callRepository;
        this.callMessageRepository = callMessageRepository;
    }

    @Transactional
    public CallMessageResponse appendMessage(Long callId, CallMessageCreateRequest request) {
        var call = callRepository.findByIdForUpdate(callId)
            .orElseThrow(() -> new ResourceNotFoundException("Call not found: " + callId));

        var nextSequenceNo = callMessageRepository.findMaxSequenceNo(callId) + 1;
        var occurredAt = request.occurredAt() != null ? request.occurredAt() : OffsetDateTime.now();

        var callMessage = callMessageRepository.saveAndFlush(new CallMessage(
                call,
                nextSequenceNo,
                request.speaker(),
                request.textContent().trim(),
                occurredAt
        ));

        return CallMessageResponse.from(callMessage);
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
