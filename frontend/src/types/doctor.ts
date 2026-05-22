import type { Specialization } from "./specialization";

export interface Doctor{
    id:number,
    fullName:string,
    createdAt:string,
    updatedAt:string,
    specialization:Specialization,
    specializations:Specialization[],
    address:string
    email?:string|null,
    phoneNumber?:string|null,
    isActive:boolean,
    defaultAppointmentMinutes:number,
    timeZone:string
}

export interface CreateDoctorPayload{
    fullName:string,
    specializationIds:number[],
    address:string,
    email?:string|null,
    phoneNumber?:string|null,
    defaultAppointmentMinutes:number,
    timeZone:string
}

export interface UpdateDoctorPayload{
    fullName?:string,
    specializationIds?:number[],
    address?:string,
    email?:string|null,
    phoneNumber?:string|null,
    defaultAppointmentMinutes?:number,
    timeZone?:string
}
