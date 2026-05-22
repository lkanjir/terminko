import api from "./api";
import type { Specialization,CreateSpecializationPayload,UpdateSpecializationPayload } from "../types/specialization";

export const specializationsPath="/specializations";

export const specializationService ={
    getAll():Promise<{content:Specialization[]}>{
        return api.get(specializationsPath).then((r)=>r.data);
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
    }
};