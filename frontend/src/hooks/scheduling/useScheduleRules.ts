import { useQuery, useMutation, useQueryClient, type QueryClient } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { availabilityPath } from "../../services/scheduling/availabilityService";
import { scheduleRuleService } from "../../services/scheduling/scheduleRuleService";
import type { CreateDoctorScheduleRulePayload, UpdateDoctorScheduleRulePayload } from "../../types/scheduling/doctorScheduleRule";
import type { CreateDoctorScheduleRuleGroupPayload, UpdateDoctorScheduleRuleGroupPayload } from "../../types/scheduling/doctorScheduleRuleGroup";
const ruleGroupsKey = (doctorId: number | null) => ["doctors", doctorId, "schedule-rule-groups"];
const rulesKey = (doctorId: number | null) => ["doctors", doctorId, "schedule-rules"];

async function refreshRuleGroupsAndRules(queryClient: QueryClient, doctorId: number) {
    await Promise.all([
        queryClient.invalidateQueries({ queryKey: ruleGroupsKey(doctorId) }),
        queryClient.invalidateQueries({ queryKey: rulesKey(doctorId) }),
    ]);
}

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

export function useUpdateRuleGroup(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: ({ groupId, payload }: { groupId: number; payload: UpdateDoctorScheduleRuleGroupPayload }) =>
            scheduleRuleService.updateRuleGroup(doctorId, groupId, payload),
        onSettled: (_result, error) => {
            if (!error || (isAxiosError(error) && error.response?.status === 404)) {
                return refreshRuleGroupsAndRules(queryClient, doctorId);
            }
        },
    });
}

export function useDeleteRuleGroup(doctorId: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (groupId: number) => scheduleRuleService.deleteRuleGroup(doctorId, groupId),
        onSettled: (_result, error) => {
            if (!error || (isAxiosError(error) && error.response?.status === 404)) {
                return refreshRuleGroupsAndRules(queryClient, doctorId);
            }
        },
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
