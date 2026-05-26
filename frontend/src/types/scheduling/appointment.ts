export type AppointmentStatus="PENDING"|"CONFIRMED"|"CANCELLED"|"COMPLETED"|"NO_SHOW";
export type AppointmentSource="ADMIN"|"AI_CALL"|"API";

export interface Appointment{
    id:number,
    doctorId:number,
    doctorName:string,
    callId:number|null,
    patientName:string|null,
    patientPhone:string|null,
    reason:string|null,
    source:AppointmentSource,
    status:AppointmentStatus,
    startsAt:string,
    endsAt:string,
    localDate:string,
    idempotencyKey:string|null,
    cancelledAt:string|null,
    createdAt:string,
    updatedAt:string
}

export interface CreateAppointmentPayload{
    doctorId:number,
    startsAt:string,
    durationMinutes?:number,
    patientName?:string,
    patientPhone?:string,
    reason?:string,
    callId?:number,
    source?:AppointmentSource,
    status?:AppointmentStatus,
    idempotencyKey?:string
}

export interface UpdateAppointmentStatusPayload{
    status:AppointmentStatus
}
