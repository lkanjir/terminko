package com.terminko.backend.calls.services;

import com.terminko.backend.calls.dtos.CallCreateRequest;
import com.terminko.backend.calls.dtos.CallResponse;
import com.terminko.backend.calls.entity.Call;
import com.terminko.backend.calls.repos.CallRepository;
import com.terminko.backend.shared.PageResponse;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import com.terminko.backend.shared.exception.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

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
