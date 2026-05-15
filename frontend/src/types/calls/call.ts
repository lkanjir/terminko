export type CallStatus="IN_PROGRESS"|"CREATED"|"COMPLETED"|"FAILED"|"MISSED";

export interface Call{
    id:number,
    elevenLabsConversationId:string,
    callerPhone:string,
    status:CallStatus,
    startedAt:string,
    endedAt:string,
    durationSeconds:0,
    summary:string,
    outcome:string,
    createdAt:string,
    updatedAt:string
}

export interface CreateCallPayload{
    elevenLabsConversationId:string,
    callerPhone:string,
    status:string
}

export interface UpdateCallPayload{
    elevenLabsConversationId?:string,
    callerPhone?:string,
    status?:string,
}