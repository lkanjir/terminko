package com.terminko.backend.elevenlabs;

import com.terminko.backend.shared.ApiEndpoints;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping(ApiEndpoints.ElevenLabs.ELEVENLABS_BASE)
public class ElevenLabsController {
    private final ElevenLabsService service;

    public ElevenLabsController(ElevenLabsService service){
        this.service=service;
    }

    @GetMapping(ApiEndpoints.ElevenLabs.ELEVENLABS_SIGNEDURL)
    public Map<String,String> getSignedUrl(){
        return Map.of("signedUrl",service.getSignedUrl());
    }
}
