import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { availabilityPath } from "../../services/scheduling/availabilityService";
import { scheduleOverrideService } from "../../services/scheduling/scheduleOverrideService";
import type { ScheduleOverrideRangePayload,UpdateScheduleOverridePayload } from "../../types/scheduling/scheduleOverride";

const overridesKey = (doctorId: number | null) => ["doctors", doctorId, "schedule-overrides"];
const overridesRangeKey = (doctorId: number | null) => ["doctors", doctorId, "schedule-overrides-range"];

export function useOverrides(doctorId: number | null, from: string | null, to: string | null) {
    return useQuery({
        queryKey: [...overridesKey(doctorId), { from, to }],
        queryFn: () => scheduleOverrideService.getAll(doctorId!, from!, to!),
        enabled: doctorId != null && from != null && to != null,
    });
}

export function useUpdateOverride(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: ({ localDate, payload }: { localDate: string; payload: UpdateScheduleOverridePayload }) =>
            scheduleOverrideService.update(doctorId, localDate, payload),
        onSuccess: async () => {
            await Promise.all([
                queryClient.invalidateQueries({ queryKey: overridesKey(doctorId) }),
                queryClient.invalidateQueries({ queryKey: [availabilityPath] }),
            ]);
        },
    });
}

export function useUpdateOverrideRange(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (payload: ScheduleOverrideRangePayload) =>
            scheduleOverrideService.updateRange(doctorId, payload),
        onSuccess: async () => {
            await Promise.all([
                queryClient.invalidateQueries({ queryKey: overridesKey(doctorId) }),
                queryClient.invalidateQueries({ queryKey: overridesRangeKey(doctorId) }),
                queryClient.invalidateQueries({ queryKey: [availabilityPath] }),
            ]);
        },
    });
}

export function useDeleteOverride(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (localDate: string) => scheduleOverrideService.delete(doctorId, localDate),
        onSuccess: async () => {
            await Promise.all([
                queryClient.invalidateQueries({ queryKey: overridesKey(doctorId) }),
                queryClient.invalidateQueries({ queryKey: [availabilityPath] }),
            ]);
        },
    });
}
