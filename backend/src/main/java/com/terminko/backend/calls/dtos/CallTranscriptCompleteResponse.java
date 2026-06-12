package com.terminko.backend.calls.dtos;

import java.util.List;

public record CallTranscriptCompleteResponse(
        CallResponse call,
        List<CallMessageResponse> messages
) {
}
