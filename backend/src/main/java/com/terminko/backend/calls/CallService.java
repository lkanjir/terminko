package com.terminko.backend.calls;

import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;

@Service
public class CallService {
    private final CallRepository callRepository;

    public CallService(CallRepository callRepository) {
        this.callRepository = callRepository;
    }

    @Transactional
    public CallResponse createCall(CallCreateRequest request){
        if(callRepository.existsByElevenLabsCallId(request.elevenLabsConversationId()))
            throw new ResourceAlreadyExistsException("Call with this id already exists: " + request.elevenLabsConversationId());

        var call = callRepository.saveAndFlush(new Call(request.elevenLabsConversationId(), request.callerPhone()));

        return CallResponse.from(call);
    }
}
