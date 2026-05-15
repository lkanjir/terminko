import type { DoctorScheduleRule } from "./doctorScheduleRule"
export interface DoctorScheduleRuleDate{
    id:number,
    rule:DoctorScheduleRule,
    workDate:string
}

export interface CreateDoctorScheduleRuleDatePayload{
    rule:DoctorScheduleRule,
    workDate:string
}

export interface UpdateDoctorScheduleRuleDatePayload{
    rule?:DoctorScheduleRule,
    workDate?:string
}