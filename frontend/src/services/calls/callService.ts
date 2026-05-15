import type { Call,CreateCallPayload,UpdateCallPayload } from "../../types/calls/call";
import api from "../api";
export const callPath="/calls";

export const callService={
    getAll():Promise<Call[]>{
        return api.get(callPath).then((r)=>r.data);
    },
    getById(id:number):Promise<Call>{
        return api.get(`${callPath}/${id}`).then((r)=>r.data);
    },
    create(payload:CreateCallPayload):Promise<Call>{
        return api.post(callPath,payload).then((r)=>r.data);
    },
    update(id:number,payload:UpdateCallPayload):Promise<Call>{
        return api.put(`${callPath}/${id}`,payload).then((r)=>r.data);
    },
    delete(id:number):Promise<void>{
        return api.delete(`${callPath}/${id}`).then((r)=>r.data);
    }
}