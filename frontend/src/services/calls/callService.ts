import type { Call,CreateCallPayload,UpdateCallStatusPayload } from "../../types/calls/call";
import type { PageResponse } from "../../types/pageResponse";
import api from "../api";
import { listFromPageOrArray, numberFromResponse } from "../response";
export const callPath="/calls";

export const callService={
    getAll():Promise<Call[]>{
        return api.get<PageResponse<Call> | Call[]>(callPath).then((r)=>listFromPageOrArray(r.data));
    },
    getById(id:number):Promise<Call>{
        return api.get(`${callPath}/${id}`).then((r)=>r.data);
    },
    create(payload:CreateCallPayload):Promise<Call>{
        return api.post(callPath,payload).then((r)=>r.data);
    },
    updateStatus(id: number, payload: UpdateCallStatusPayload): Promise<Call> {
        return api.patch<Call>(`${callPath}/${id}/status`, payload).then((response) => response.data);
    },
    getCount():Promise<number>{
        return api.get(`${callPath}/count`).then((r)=>numberFromResponse(r.data));
    },
    getAverageDuration():Promise<number>{
        return api.get(`${callPath}/avg-duration`).then((r)=>numberFromResponse(r.data));
    }
}
