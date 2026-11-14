export type CallStatus="IN_PROGRESS"|"CREATED"|"COMPLETED"|"FAILED"|"MISSED";
export type UnsuccessfulCallStatus = Extract<CallStatus, "FAILED" | "MISSED">;

export interface Call{
    id:number,
    elevenLabsConversationId:string,
    callerPhone:string|null,
    status:CallStatus,
    startedAt:string|null,
    endedAt:string|null,
    durationSeconds:number|null,
    summary:string|null,
    outcome:string|null,
    createdAt:string,
    updatedAt:string
}

export interface CreateCallPayload{
    elevenLabsConversationId:string,
    callerPhone:string,
}

export interface UpdateCallPayload{
    elevenLabsConversationId?:string,
    callerPhone?:string,
    status?:string,
}

export interface UpdateCallStatusPayload {
    status: UnsuccessfulCallStatus;
    endedAt: string;
    durationSeconds?: number;
    summary?: string;
    outcome?: string;
}
