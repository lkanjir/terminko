import type { TimeWindow } from "./timeWindow";
export type ScheduleOverrideMode = "AVAILABLE" | "UNAVAILABLE" | "CUSTOM";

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

export interface CreateScheduleOverridePayload {
    doctorId: number;
    localDate: string;
    mode: ScheduleOverrideMode;
    reason?: string;
    windows?: TimeWindow[];
}

export interface UpdateScheduleOverridePayload {
    localDate?: string;
    mode?: ScheduleOverrideMode;
    reason?: string;
    windows?: TimeWindow[];
}