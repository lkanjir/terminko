import type { Call,CreateCallPayload } from "../../types/calls/call";
import api from "../api";
export const callPath="/calls";

export const callService={
    getAll():Promise<{content:Call[]}>{
        return api.get(callPath).then((r)=>r.data);
    },
    getById(id:number):Promise<Call>{
        return api.get(`${callPath}/${id}`).then((r)=>r.data);
    },
    create(payload:CreateCallPayload):Promise<Call>{
        return api.post(callPath,payload).then((r)=>r.data);
    }
}