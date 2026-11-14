import type { CreateDoctorPayload,UpdateDoctorPayload,Doctor } from "../types/doctor";
import type { PageResponse } from "../types/pageResponse";
import api from "./api";
import { allPages, numberFromResponse } from "./response";

export const doctorsPath="/doctors";

export const doctorService = {
    getAll():Promise<Doctor[]>{
        return allPages<Doctor>((page, size) => api.get<PageResponse<Doctor> | Doctor[]>(doctorsPath, {
            params: { page, size, sort: "id,asc" },
        }).then((r) => r.data));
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
    updateActive(id: number, active: boolean): Promise<Doctor> {
        return api.patch<Doctor>(`${doctorsPath}/${id}/active`, { active }).then((response) => response.data);
    },
    delete(id:number):Promise<void>{
        return api.delete(`${doctorsPath}/${id}`).then((r)=>r.data);
    },
    getCount():Promise<number>{
        return api.get(`${doctorsPath}/count`).then((r)=>numberFromResponse(r.data));
    },
    getWorkingCount():Promise<number>{
        return api.get(`${doctorsPath}/count/working`).then((r)=>numberFromResponse(r.data));
    },
    getOnLeaveCount():Promise<number>{
        return api.get(`${doctorsPath}/count/on-leave`).then((r)=>numberFromResponse(r.data));
    }
}
