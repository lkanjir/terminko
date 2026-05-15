import type { Doctor } from "../doctor"
export interface DoctorScheduleRuleGroup{
    id:number,
    doctor:Doctor,
    name:string,
    createdAt:string,
    updatedAt:string,
}

export interface CreateDoctorScheduleRuleGroup{
    doctor:Doctor,
    name:string,
}

export interface UpdateDoctorScheduleRuleGroup{
    name?:string,
}