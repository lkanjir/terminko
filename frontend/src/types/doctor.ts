import type { Specialization } from "./specialization";

export interface Doctor{
    id:number,
    fullName:string,
    createdAt:string,
    updatedAt:string,
    specialization:Specialization,
    address:string
    isActive:boolean,
    defaultAppointmentMinutes:number,
    timeZone:string
}

export interface CreateDoctorPayload{
    fullName:string,
    specialization:Specialization,
    address:string,
    isActive:boolean,
    defaultAppointmentMinutes:number,
    timeZone:string
}

export interface UpdateDoctorPayload{
    fullName?:string,
    specialization?:Specialization,
    address?:string,
    isActive?:boolean,
    defaultAppointmentMinutes?:number,
    timeZone?:string
}