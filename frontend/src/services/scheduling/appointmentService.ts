import type {
    Appointment,
    AppointmentStatus,
    CreateAppointmentPayload,
    RescheduleAppointmentPayload,
    UpdateAppointmentDetailsPayload,
    UpdateAppointmentStatusPayload,
} from "../../types/scheduling/appointment";
import type { AppointmentEmailNotification } from "../../types/scheduling/appointmentEmailNotification";
import api from "../api";

export const appointmentPath="/appointments";
export const appointmentService = {
    getAll(params: { doctorId?: number; from: string; to: string; status?: AppointmentStatus }):Promise<Appointment[]>{
        return api.get(appointmentPath, { params }).then((r)=>r.data);
    },
    getById(id:number):Promise<Appointment>{
        return api.get(`${appointmentPath}/${id}`).then((r)=>r.data);
    },
    create(payload:CreateAppointmentPayload):Promise<Appointment>{
        return api.post(appointmentPath,payload).then((r)=>r.data);
    },
    updateStatus(id:number,payload:UpdateAppointmentStatusPayload):Promise<Appointment>{
        return api.patch(`${appointmentPath}/${id}/status`,payload).then((r)=>r.data);
    },
    reschedule(id: number, payload: RescheduleAppointmentPayload): Promise<Appointment> {
        return api.patch<Appointment>(`${appointmentPath}/${id}/reschedule`, payload).then((response) => response.data);
    },
    updateDetails(id: number, payload: UpdateAppointmentDetailsPayload): Promise<Appointment> {
        return api.put<Appointment>(`${appointmentPath}/${id}/details`, payload).then((response) => response.data);
    },
    getEmailNotifications(id: number): Promise<AppointmentEmailNotification[]> {
        return api.get<AppointmentEmailNotification[]>(`${appointmentPath}/${id}/email-notifications`).then((response) => response.data);
    },
}
