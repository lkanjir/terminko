import type { Appointment,CreateAppointmentPayload,UpdateAppointmentPayload } from "../../types/scheduling/appointment";
import api from "../api";

export const appointmentPath="/appointments";
export const appointmentService = {
    getAll():Promise<{content:Appointment[]}>{
        return api.get(appointmentPath).then((r)=>r.data);
    },
    getById(id:number):Promise<Appointment>{
        return api.get(`${appointmentPath}/${id}`).then((r)=>r.data);
    },
    create(payload:CreateAppointmentPayload):Promise<Appointment>{
        return api.post(appointmentPath,payload).then((r)=>r.data);
    },
    update(id:number,payload:UpdateAppointmentPayload):Promise<Appointment>{
        return api.put(`${appointmentPath}/${id}`,payload).then((r)=>r.data);
    },
    delete(id:number):Promise<void>{
        return api.delete(`${appointmentPath}/${id}`).then((r)=>r.data);
    }
}