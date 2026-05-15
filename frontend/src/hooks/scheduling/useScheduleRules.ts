import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { scheduleRuleService } from "../../services/scheduling/scheduleRuleService";
import type { CreateDoctorScheduleRulePayload, UpdateDoctorScheduleRulePayload } from "../../types/scheduling/doctorScheduleRule";
import type { CreateDoctorScheduleRuleGroupPayload } from "../../types/scheduling/doctorScheduleRuleGroup";
const ruleGroupsKey = (doctorId: number) => ["doctors", doctorId, "schedule-rule-groups"];
const rulesKey = (doctorId: number) => ["doctors", doctorId, "schedule-rules"];

export function useRuleGroups(doctorId: number) {
    return useQuery({
        queryKey: ruleGroupsKey(doctorId),
        queryFn: () => scheduleRuleService.getRuleGroups(doctorId),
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

export function useRules(doctorId: number) {
    return useQuery({
        queryKey: rulesKey(doctorId),
        queryFn: () => scheduleRuleService.getRules(doctorId),
    });
}

export function useCreateRule(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (payload: CreateDoctorScheduleRulePayload) =>
            scheduleRuleService.createRule(doctorId, payload),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: rulesKey(doctorId) }),
    });
}

export function useUpdateRule(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: ({ ruleId, payload }: { ruleId: number; payload: UpdateDoctorScheduleRulePayload }) =>
            scheduleRuleService.updateRule(doctorId, ruleId, payload),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: rulesKey(doctorId) }),
    });
}

export function useDeleteRule(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (ruleId: number) => scheduleRuleService.deleteRule(doctorId, ruleId),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: rulesKey(doctorId) }),
    });
}