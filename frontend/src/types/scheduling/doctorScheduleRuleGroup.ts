import type { Doctor } from "../doctor"
export interface DoctorScheduleRuleGroup{
    id:number,
    doctor:Doctor,
    name:string,
    createdAt:string,
    updatedAt:string,
}

export interface CreateDoctorScheduleRuleGroupPayload{
    name:string,
}

export interface UpdateDoctorScheduleRuleGroupPayload{
    name?:string,
}