import type { Call } from "./call";
export interface CallMessage{
    id:number,
    call:Call,
    sequenceNo:number,
    speaker:string,
    textContent:string,
    occuredAt:string,
    createdAt:string
}

export interface CreateCallMessagePayload{
    call:Call,
    sequenceNo:number,
    speaker:string,
    textContent:string,
    occuredAt:string
}

export interface UpdateCallMessagePayload{
    call?:Call,
    sequenceNo?:number,
    speaker?:string,
    textContent?:string,
    occuredAt?:string,
}