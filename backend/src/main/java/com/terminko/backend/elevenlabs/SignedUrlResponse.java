package com.terminko.backend.elevenlabs;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SignedUrlResponse(@JsonProperty("signed_url") String signedUrl) {
}
