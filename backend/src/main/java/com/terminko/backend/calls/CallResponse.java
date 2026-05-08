package com.terminko.backend.calls;

import java.time.OffsetDateTime;

public record CallResponse(
        Long id,
        String elevenLabsConversationId,
        String callerPhone,
        CallStatus status,
        OffsetDateTime startedAt,
        OffsetDateTime endedAt,
        Integer durationSeconds,
        String summary,
        String outcome,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static CallResponse from(Call call) {
        return new CallResponse(
                call.getId(),
                call.getElevenLabsCallId(),
                call.getCallerPhone(),
                call.getStatus(),
                call.getStartedAt(),
                call.getEndedAt(),
                call.getDurationSeconds(),
                call.getSummary(),
                call.getOutcome(),
                call.getCreatedAt(),
                call.getUpdatedAt()
        );
    }
}
