package com.terminko.backend.elevenlabs;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class ElevenLabsService {
    private final RestClient restClient;
    private final ElevenLabsProperties props;

    public ElevenLabsService(ElevenLabsProperties props){
        this.props=props;
        this.restClient= RestClient.builder().baseUrl(props.baseUrl()).defaultHeader("xi-api-key",props.apiKey()).build();
    }

    public String getSignedUrl(){
        var response=restClient.get()
                .uri(uri->uri.path("/v1/convai/conversation/get-signed-url")
                        .queryParam("agent_id",props.agentId()).build())
                .retrieve().body(SignedUrlResponse.class);

        if(response==null || response.signedUrl() == null){
            throw new IllegalStateException("ElevenLabs didn't return signed URL");
        }
        return response.signedUrl();
    }
}
