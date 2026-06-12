import type { Call } from "./call";

export type CallMessageSpeaker="CALLER"|"AGENT"|"SYSTEM";

export interface CallMessage{
    id:number,
    callId:number,
    sequenceNo:number,
    speaker:CallMessageSpeaker,
    textContent:string,
    occurredAt:string,
    createdAt:string
}

export interface TranscriptMessagePayload{
    speaker:CallMessageSpeaker,
    textContent:string,
    occurredAt?:string
}

export interface CompleteCallWithTranscriptPayload{
    elevenLabsConversationId:string,
    endedAt:string,
    durationSeconds:number,
    summary:string,
    outcome:string,
    transcript:TranscriptMessagePayload[]
}

export interface CompleteCallWithTranscriptResponse{
    call:Call,
    messages:CallMessage[]
}
