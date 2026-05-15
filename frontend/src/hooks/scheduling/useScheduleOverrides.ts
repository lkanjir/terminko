import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { scheduleOverrideService } from "../../services/scheduling/scheduleOverrideService";
import type { CreateScheduleOverridePayload,UpdateScheduleOverridePayload } from "../../types/scheduling/scheduleOverride";

const overridesKey = (doctorId: number) => ["doctors", doctorId, "schedule-overrides"];
const overridesRangeKey = (doctorId: number) => ["doctors", doctorId, "schedule-overrides-range"];

export function useOverrides(doctorId: number, from: string, to: string) {
    return useQuery({
        queryKey: [...overridesKey(doctorId), { from, to }],
        queryFn: () => scheduleOverrideService.getAll(doctorId, from, to),
    });
}

export function useUpdateOverride(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: ({ localDate, payload }: { localDate: string; payload: UpdateScheduleOverridePayload }) =>
            scheduleOverrideService.update(doctorId, localDate, payload),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: overridesKey(doctorId) }),
    });
}

export function useUpdateOverrideRange(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (payload: CreateScheduleOverridePayload[]) =>
            scheduleOverrideService.updateRange(doctorId, payload),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: overridesRangeKey(doctorId) }),
    });
}

export function useDeleteOverride(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (localDate: string) => scheduleOverrideService.delete(doctorId, localDate),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: overridesKey(doctorId) }),
    });
}