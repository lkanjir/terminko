package com.terminko.backend.calls;

import com.terminko.backend.calls.dtos.CallCreateRequest;
import com.terminko.backend.calls.dtos.CallMessageCreateRequest;
import com.terminko.backend.calls.dtos.CallMessageResponse;
import com.terminko.backend.calls.dtos.CallResponse;
import com.terminko.backend.calls.services.CallMessageService;
import com.terminko.backend.calls.services.CallService;
import com.terminko.backend.shared.ApiEndpoints;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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

    @GetMapping(ApiEndpoints.Calls.GET_BY_ID)
    CallResponse getById(@Valid @NotNull @Positive @PathVariable Long id){
        return callService.getCallById(id);
    }
}
