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

export interface CreateCallMessagePayload{
    speaker:string,
    textContent:string,
    occurredAt?:string
}
