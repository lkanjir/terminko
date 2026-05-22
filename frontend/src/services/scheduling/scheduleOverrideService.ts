import api from "../api";
import type { ScheduleOverride,CreateScheduleOverridePayload,UpdateScheduleOverridePayload } from "../../types/scheduling/scheduleOverride";
const overridesPath = (doctorId: number) => `/doctors/${doctorId}/schedule-overrides`;
const overridePath = (doctorId: number, localDate: string) => `${overridesPath(doctorId)}/${localDate}`;
const overridesRangePath = (doctorId: number) => `/doctors/${doctorId}/schedule-overrides-range`;

export const scheduleOverrideService = {
    getAll(doctorId: number, from: string, to: string): Promise<{content:ScheduleOverride[]}> {
        return api.get(overridesPath(doctorId), { params: { from, to } }).then((r) => r.data);
    },

    update(doctorId: number, localDate: string, payload: UpdateScheduleOverridePayload): Promise<ScheduleOverride> {
        return api.put(overridePath(doctorId, localDate), payload).then((r) => r.data);
    },

    updateRange(doctorId: number, payload: CreateScheduleOverridePayload[]): Promise<ScheduleOverride[]> {
        return api.put(overridesRangePath(doctorId), payload).then((r) => r.data);
    },

    delete(doctorId: number, localDate: string): Promise<void> {
        return api.delete(overridePath(doctorId, localDate)).then((r) => r.data);
    },
}