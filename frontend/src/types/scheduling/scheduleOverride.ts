import type { TimeWindow } from "./timeWindow";
export type ScheduleOverrideMode = "CLOSED" | "REPLACE" | "ADD";

export interface ScheduleOverride{
    id: number;
    doctorId: number;
    localDate: string;
    mode: ScheduleOverrideMode;
    reason: string;
    windows: TimeWindow[];
    createdAt: string;
    updatedAt: string;
}

export interface ScheduleOverridePayload {
    mode: ScheduleOverrideMode;
    reason?: string;
    windows?: TimeWindow[];
}

export interface ScheduleOverrideRangePayload {
    fromDate: string;
    toDate: string;
    mode: ScheduleOverrideMode;
    reason?: string;
    windows?: TimeWindow[];
}

export type CreateScheduleOverridePayload = ScheduleOverridePayload;
export type UpdateScheduleOverridePayload = ScheduleOverridePayload;
