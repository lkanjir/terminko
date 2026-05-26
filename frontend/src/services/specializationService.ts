import api from "./api";
import type { Specialization,CreateSpecializationPayload,UpdateSpecializationPayload } from "../types/specialization";
import type { PageResponse } from "../types/pageResponse";

export const specializationsPath="/specializations";

function listFromResponse(data: PageResponse<Specialization> | Specialization[]) {
    return Array.isArray(data) ? data : data.content ?? [];
}

export const specializationService ={
    getAll():Promise<Specialization[]>{
        return api.get<PageResponse<Specialization> | Specialization[]>(specializationsPath).then((r)=>listFromResponse(r.data));
    },
    getById(id:number):Promise<Specialization>{
        return api.get(`${specializationsPath}/${id}`).then((r)=>r.data);
    },
    create(payload:CreateSpecializationPayload):Promise<Specialization>{
        return api.post(specializationsPath,payload).then((r)=>r.data);
    },
    update(id:number,payload:UpdateSpecializationPayload):Promise<Specialization>{
        return api.put(`${specializationsPath}/${id}`,payload).then((r)=>r.data);
    },
    delete(id:number):Promise<void>{
        return api.delete(`${specializationsPath}/${id}`).then((r)=>r.data);
    },
    getCount():Promise<number>{
        return api.get(`${specializationsPath}/count`).then((r)=>r.data);
    }
};
