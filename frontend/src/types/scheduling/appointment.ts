import type { Doctor } from "../doctor";
export type AppointmentStatus="PENDING"|"CONFIRMED"|"CANCELLED"|"COMPLETED"|"NO_SHOW";
export type AppointmentSource="ADMIN"|"AI_CALL"|"API";

export interface Appointment{
    id:number,
    doctor:Doctor,
    status:AppointmentStatus,
    startsAt:string,
    endsAt:string
}

export interface CreateAppointmentPayload{
    doctor:Doctor,
    status:AppointmentStatus,
    startsAt:string,
    endsAt:string
}

export interface UpdateAppointmentPayload{
    doctor?:Doctor,
    status?:AppointmentStatus,
    startsAt?:string,
    endsAt?:string
}