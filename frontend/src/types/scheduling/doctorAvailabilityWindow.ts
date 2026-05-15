import type { Doctor } from "../doctor"
export interface DoctorAvailabilityWindow{
    id:number,
    doctor:Doctor,
    localDate:string,
    startsAt:string,
    endsAt:string,
    generatedAt:string
}

export interface CreateDoctorAvailabilityWindowPayload{
    doctor:Doctor,
    localDate:string,
    startsAt:string,
    endsAt:string
}

export interface UpdateDoctorAvailabilityWindowPayload{
    doctor?:Doctor,
    localDate?:string,
    startsAt?:string,
    endsAt?:string
}