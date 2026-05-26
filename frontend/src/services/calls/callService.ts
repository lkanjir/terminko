import type { Call,CreateCallPayload } from "../../types/calls/call";
import type { PageResponse } from "../../types/pageResponse";
import api from "../api";
export const callPath="/calls";

function listFromResponse(data: PageResponse<Call> | Call[]) {
    return Array.isArray(data) ? data : data.content ?? [];
}

export const callService={
    getAll():Promise<Call[]>{
        return api.get<PageResponse<Call> | Call[]>(callPath).then((r)=>listFromResponse(r.data));
    },
    getById(id:number):Promise<Call>{
        return api.get(`${callPath}/${id}`).then((r)=>r.data);
    },
    create(payload:CreateCallPayload):Promise<Call>{
        return api.post(callPath,payload).then((r)=>r.data);
    },
    getCount():Promise<number>{
        return api.get(`${callPath}/count`).then((r)=>r.data);
    },
    getAverageDuration():Promise<number>{
        return api.get(`${callPath}/avg-duration`).then((r)=>r.data);
    }
}
