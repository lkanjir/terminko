import { callPath } from "./callService";
import type { CallMessage,CreateCallMessagePayload } from "../../types/calls/callMessage";
import api from "../api";

export const callMessageService = {
    append(callId:number,payload:CreateCallMessagePayload):Promise<CallMessage>{
        return api.post(`${callPath}/${callId}/messages`,payload).then((r)=>r.data);
    },
}