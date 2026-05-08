package com.terminko.backend.calls;

import com.terminko.backend.calls.dtos.CallCreateRequest;
import com.terminko.backend.calls.dtos.CallResponse;
import com.terminko.backend.shared.ApiEndpoints;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CallController {
    private final CallService callService;

    public CallController(CallService callService) {
        this.callService = callService;
    }

    @PostMapping(ApiEndpoints.Calls.POST)
    ResponseEntity<CallResponse> post (@Valid @RequestBody CallCreateRequest request){
        var response = callService.createCall(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
