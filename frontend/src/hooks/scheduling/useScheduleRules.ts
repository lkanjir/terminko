import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { availabilityPath } from "../../services/scheduling/availabilityService";
import { scheduleRuleService } from "../../services/scheduling/scheduleRuleService";
import type { CreateDoctorScheduleRulePayload, UpdateDoctorScheduleRulePayload } from "../../types/scheduling/doctorScheduleRule";
import type { CreateDoctorScheduleRuleGroupPayload } from "../../types/scheduling/doctorScheduleRuleGroup";
const ruleGroupsKey = (doctorId: number | null) => ["doctors", doctorId, "schedule-rule-groups"];
const rulesKey = (doctorId: number | null) => ["doctors", doctorId, "schedule-rules"];

export function useRuleGroups(doctorId: number | null) {
    return useQuery({
        queryKey: ruleGroupsKey(doctorId),
        queryFn: () => scheduleRuleService.getRuleGroups(doctorId!),
        enabled: doctorId != null,
    });
}

export function useCreateRuleGroup(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (payload: CreateDoctorScheduleRuleGroupPayload) =>
            scheduleRuleService.createRuleGroup(doctorId, payload),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: ruleGroupsKey(doctorId) }),
    });
}

export function useRules(doctorId: number | null) {
    return useQuery({
        queryKey: rulesKey(doctorId),
        queryFn: () => scheduleRuleService.getRules(doctorId!),
        enabled: doctorId != null,
    });
}

export function useCreateRule(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (payload: CreateDoctorScheduleRulePayload) =>
            scheduleRuleService.createRule(doctorId, payload),
        onSuccess: async () => {
            await Promise.all([
                queryClient.invalidateQueries({ queryKey: rulesKey(doctorId) }),
                queryClient.invalidateQueries({ queryKey: [availabilityPath] }),
            ]);
        },
    });
}

export function useUpdateRule(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: ({ ruleId, payload }: { ruleId: number; payload: UpdateDoctorScheduleRulePayload }) =>
            scheduleRuleService.updateRule(doctorId, ruleId, payload),
        onSuccess: async () => {
            await Promise.all([
                queryClient.invalidateQueries({ queryKey: rulesKey(doctorId) }),
                queryClient.invalidateQueries({ queryKey: [availabilityPath] }),
            ]);
        },
    });
}

export function useDeleteRule(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (ruleId: number) => scheduleRuleService.deleteRule(doctorId, ruleId),
        onSuccess: async () => {
            await Promise.all([
                queryClient.invalidateQueries({ queryKey: rulesKey(doctorId) }),
                queryClient.invalidateQueries({ queryKey: [availabilityPath] }),
            ]);
        },
    });
}
