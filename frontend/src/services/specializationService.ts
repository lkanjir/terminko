import api from "./api";
import type { Specialization,CreateSpecializationPayload,UpdateSpecializationPayload } from "../types/specialization";
import type { PageResponse } from "../types/pageResponse";
import { allPages, numberFromResponse } from "./response";

export const specializationsPath="/specializations";

export const specializationService ={
    getAll():Promise<Specialization[]>{
        return allPages<Specialization>((page, size) => api.get<PageResponse<Specialization> | Specialization[]>(specializationsPath, {
            params: { page, size, sort: "id,asc" },
        }).then((r) => r.data));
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
        return api.get(`${specializationsPath}/count`).then((r)=>numberFromResponse(r.data));
    }
};
