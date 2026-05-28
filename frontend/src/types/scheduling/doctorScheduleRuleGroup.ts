export interface DoctorScheduleRuleGroup{
    id:number,
    doctorId:number,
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
