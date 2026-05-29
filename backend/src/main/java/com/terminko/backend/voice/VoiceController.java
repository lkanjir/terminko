package com.terminko.backend.voice;

import com.terminko.backend.shared.ApiEndpoints;
import com.terminko.backend.shared.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class VoiceController {
    private static final String TOOL_TOKEN_HEADER = "X-Tool-Token";

    private final VoiceDoctorService voiceDoctorService;
    private final VoiceToolTokenValidator tokenValidator;

    public VoiceController(VoiceDoctorService voiceDoctorService, VoiceToolTokenValidator tokenValidator) {
        this.voiceDoctorService = voiceDoctorService;
        this.tokenValidator = tokenValidator;
    }

    @GetMapping(ApiEndpoints.Voice.DOCTORS)
    PageResponse<VoiceDoctorResponse> getDoctors(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader,
            @RequestHeader(value = TOOL_TOKEN_HEADER, required = false) String toolTokenHeader,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        tokenValidator.requireAuthorized(authorizationHeader, toolTokenHeader);
        return voiceDoctorService.getAllDoctors(pageable);
    }
}
