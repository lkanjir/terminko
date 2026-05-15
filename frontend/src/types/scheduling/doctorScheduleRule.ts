import type { Doctor } from "../doctor";
import type { DoctorScheduleRuleGroup } from "./doctorScheduleRuleGroup";
import type { DoctorScheduleRuleDate } from "./doctorScheduleRuleDate";

export type ScheduleRecurrenceType = "RRULE"|"DATES";

export interface DoctorScheduleRule{
    id:number,
    doctor:Doctor,
    group:DoctorScheduleRuleGroup,
    name:string,
    recurrenceType:ScheduleRecurrenceType,
    dtStartDate:string,
    untilDate:string,
    rrule:string,
    startTime:string,
    endTime:string,
    endsNextDay:boolean,
    active:boolean,
    createdAt:string,
    updatedAt:string,
    dates:DoctorScheduleRuleDate[]
}

export interface CreateDoctorScheduleRulePayload{
    name: string;
    groupId?: number;
    recurrenceType: ScheduleRecurrenceType;
    dtstartDate: string;
    untilDate?: string;
    rrule?: string;
    dates?: string[];
    startTime: string;
    endTime: string;
    endsNextDay?: boolean;
}
export interface UpdateDoctorScheduleRulePayload{
    name?: string;
    groupId?: number;
    recurrenceType?: ScheduleRecurrenceType;
    dtstartDate?: string;
    untilDate?: string;
    rrule?: string;
    dates?: string[];
    startTime?: string;
    endTime?: string;
    endsNextDay?: boolean;
}