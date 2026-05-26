import type { CreateDoctorPayload,UpdateDoctorPayload,Doctor } from "../types/doctor";
import type { PageResponse } from "../types/pageResponse";
import api from "./api";

export const doctorsPath="/doctors";

function listFromResponse(data: PageResponse<Doctor> | Doctor[]) {
    return Array.isArray(data) ? data : data.content ?? [];
}

export const doctorService = {
    getAll():Promise<Doctor[]>{
        return api.get<PageResponse<Doctor> | Doctor[]>(doctorsPath).then((r)=>listFromResponse(r.data));
    },
    getById(id:number):Promise<Doctor>{
        return api.get(`${doctorsPath}/${id}`).then((r)=>r.data);
    },
    create(payload:CreateDoctorPayload):Promise<Doctor>{
        return api.post(doctorsPath,payload).then((r)=>r.data);
    },
    update(id:number,payload:UpdateDoctorPayload):Promise<Doctor>{
        return api.put(`${doctorsPath}/${id}`,payload).then((r)=>r.data);
    },
    delete(id:number):Promise<void>{
        return api.delete(`${doctorsPath}/${id}`).then((r)=>r.data);
    },
    getCount():Promise<number>{
        return api.get(`${doctorsPath}/count`).then((r)=>r.data);
    },
    getWorkingCount():Promise<number>{
        return api.get(`${doctorsPath}/count/working`).then((r)=>r.data);
    },
    getOnLeaveCount():Promise<number>{
        return api.get(`${doctorsPath}/count/on-leave`).then((r)=>r.data);
    }
}
