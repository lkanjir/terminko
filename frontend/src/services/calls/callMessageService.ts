import { callPath } from "./callService";
import type { CallMessage,CompleteCallWithTranscriptPayload,CompleteCallWithTranscriptResponse } from "../../types/calls/callMessage";
import api from "../api";

export const callMessageService = {
    getAll(callId:number):Promise<CallMessage[]>{
        return api.get(`${callPath}/${callId}/messages`).then((r)=>r.data);
    },
    completeWithTranscript(callId:number,payload:CompleteCallWithTranscriptPayload):Promise<CompleteCallWithTranscriptResponse>{
        return api.post(`${callPath}/${callId}/messages`,payload).then((r)=>r.data);
    },
    completeWithTranscriptByConversation(payload:CompleteCallWithTranscriptPayload):Promise<CompleteCallWithTranscriptResponse>{
        return api.post(`${callPath}/messages`,payload).then((r)=>r.data);
    },
}
