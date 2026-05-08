package com.terminko.backend.calls.services;

import com.terminko.backend.calls.dtos.CallCreateRequest;
import com.terminko.backend.calls.dtos.CallResponse;
import com.terminko.backend.calls.entity.Call;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class CallService {
    private final CallRepository callRepository;

    public CallService(CallRepository callRepository) {
        this.callRepository = callRepository;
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
}
