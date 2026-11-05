package com.terminko.backend.calls;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.terminko.backend.calls.dtos.*;
import com.terminko.backend.calls.services.CallMessageService;
import com.terminko.backend.calls.services.CallService;
import com.terminko.backend.shared.ApiEndpoints;
import com.terminko.backend.shared.PageResponse;
import com.terminko.backend.shared.exception.BusinessValidationException;
import jakarta.validation.Valid;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
public class CallController {
    private final CallService callService;
    private final CallMessageService callMessageService;
    private final ElevenLabsWebhookSignatureVerifier webhookSignatureVerifier;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public CallController(CallService callService, CallMessageService callMessageService,
                          ElevenLabsWebhookSignatureVerifier webhookSignatureVerifier,
                          ObjectMapper objectMapper, Validator validator) {
        this.callService = callService;
        this.callMessageService = callMessageService;
        this.webhookSignatureVerifier = webhookSignatureVerifier;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @PostMapping(ApiEndpoints.Calls.POST)
    ResponseEntity<CallResponse> post (@Valid @RequestBody CallCreateRequest request){
        var response = callService.createCall(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(ApiEndpoints.Calls.POST_MESSAGE)
    ResponseEntity<CallTranscriptCompleteResponse> postMessage(
            @Valid @NotNull @Positive @PathVariable Long id,
            @Valid @RequestBody CallTranscriptCompleteRequest request
    ){
        var response = callMessageService.completeCallWithTranscript(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(ApiEndpoints.Calls.POST_TRANSCRIPT)
    ResponseEntity<CallTranscriptCompleteResponse> postTranscript(
            @RequestHeader(value = "ElevenLabs-Signature", required = false) String signature,
            @RequestBody byte[] rawBody
    ){
        var payloadHash = webhookSignatureVerifier.verify(rawBody, signature);
        final ElevenLabsPostCallWebhookRequest request;
        try {
            request = objectMapper.readValue(rawBody, ElevenLabsPostCallWebhookRequest.class);
        } catch (JacksonException ex) {
            throw new BusinessValidationException("Request body is missing or malformed.");
        }
        if (request == null) {
            throw new BusinessValidationException("Request body is missing or malformed.");
        }
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        var response = callMessageService.completeCallWithElevenLabsWebhook(request, payloadHash);
        return ResponseEntity.ok(response);
    }

    @GetMapping(ApiEndpoints.Calls.GET_MESSAGES)
    java.util.List<CallMessageResponse> getMessages(@Valid @NotNull @Positive @PathVariable Long id) {
        return callMessageService.getMessages(id);
    }

    @GetMapping(ApiEndpoints.Calls.GET_BY_ID)
    CallResponse getById(@Valid @NotNull @Positive @PathVariable Long id){
        return callService.getCallById(id);
    }

    @PatchMapping(ApiEndpoints.Calls.UPDATE_STATUS)
    CallResponse updateStatus(
            @Valid @NotNull @Positive @PathVariable Long id,
            @Valid @RequestBody CallStatusUpdateRequest request
    ) {
        return callService.finishUnsuccessfulCall(id, request);
    }

    @GetMapping(ApiEndpoints.Calls.GET_ALL)
    PageResponse<CallResponse> getAll(@PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable){
        return callService.getAllCalls(pageable);
    }

    @GetMapping(ApiEndpoints.Calls.GET_COUNT)
    Long count(){
        return callService.getCount();
    }

    @GetMapping(ApiEndpoints.Calls.GET_AVG_DURATION)
    Double getAvgDuration(){
        return callService.getAverageDuration();
    }

}
