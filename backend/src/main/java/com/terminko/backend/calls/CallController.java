package com.terminko.backend.calls;

import com.terminko.backend.calls.dtos.*;
import com.terminko.backend.calls.services.CallMessageService;
import com.terminko.backend.calls.services.CallService;
import com.terminko.backend.shared.ApiEndpoints;
import com.terminko.backend.shared.PageResponse;
import jakarta.validation.Valid;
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

    public CallController(CallService callService, CallMessageService callMessageService) {
        this.callService = callService;
        this.callMessageService = callMessageService;
    }

    @PostMapping(ApiEndpoints.Calls.POST)
    ResponseEntity<CallResponse> post (@Valid @RequestBody CallCreateRequest request){
        var response = callService.createCall(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(ApiEndpoints.Calls.POST_MESSAGE)
    ResponseEntity<CallMessageResponse> postMessage(
            @Valid @NotNull @Positive @PathVariable Long id,
            @Valid @RequestBody CallMessageCreateRequest request
    ){
        var response = callMessageService.appendMessage(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping(ApiEndpoints.Calls.GET_MESSAGES)
    java.util.List<CallMessageResponse> getMessages(@Valid @NotNull @Positive @PathVariable Long id) {
        return callMessageService.getMessages(id);
    }

    @GetMapping(ApiEndpoints.Calls.GET_BY_ID)
    CallResponse getById(@Valid @NotNull @Positive @PathVariable Long id){
        return callService.getCallById(id);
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

    @PostMapping(ApiEndpoints.Calls.POST_COMPLETE_CALL)
    CallResponse completeCall(@NotNull @Positive @PathVariable Long id, @Valid @RequestBody CallCompleteRequest request){
        return callService.completeCall(id, request);
    }
}
