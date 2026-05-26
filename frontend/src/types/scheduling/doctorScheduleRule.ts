export type ScheduleRecurrenceType = "RRULE"|"DATES";

export interface DoctorScheduleRule{
    id:number,
    doctorId:number,
    groupId:number|null,
    name:string,
    recurrenceType:ScheduleRecurrenceType,
    dtstartDate:string,
    untilDate:string|null,
    rrule:string|null,
    startTime:string,
    endTime:string,
    endsNextDay:boolean,
    active:boolean,
    createdAt:string,
    updatedAt:string,
    dates:string[]
}

export interface DoctorScheduleRulePayload{
    name: string;
    groupId?: number|null;
    recurrenceType: ScheduleRecurrenceType;
    dtstartDate: string;
    untilDate?: string|null;
    rrule?: string|null;
    dates?: string[];
    startTime: string;
    endTime: string;
    endsNextDay?: boolean;
}

export type CreateDoctorScheduleRulePayload = DoctorScheduleRulePayload;
export type UpdateDoctorScheduleRulePayload = DoctorScheduleRulePayload;
