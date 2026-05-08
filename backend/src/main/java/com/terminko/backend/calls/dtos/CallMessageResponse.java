package com.terminko.backend.calls.dtos;

import com.terminko.backend.calls.entity.CallMessage;
import com.terminko.backend.calls.entity.CallMessageSpeaker;

import java.time.OffsetDateTime;

public record CallMessageResponse(
        Long id,
        Long callId,
        Integer sequenceNo,
        CallMessageSpeaker speaker,
        String textContent,
        OffsetDateTime occurredAt,
        OffsetDateTime createdAt
) {
    public static CallMessageResponse from(CallMessage callMessage) {
        return new CallMessageResponse(
                callMessage.getId(),
                callMessage.getCall().getId(),
                callMessage.getSequenceNo(),
                callMessage.getSpeaker(),
                callMessage.getTextContent(),
                callMessage.getOccurredAt(),
                callMessage.getCreatedAt()
        );
    }
}
