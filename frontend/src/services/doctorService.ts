import type { CreateDoctorPayload,UpdateDoctorPayload,Doctor } from "../types/doctor";
import api from "./api";

export const doctorsPath="/doctors";

export const doctorService = {
    getAll():Promise<{content:Doctor[]}>{
        return api.get(doctorsPath).then((r)=>r.data);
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
    }
}