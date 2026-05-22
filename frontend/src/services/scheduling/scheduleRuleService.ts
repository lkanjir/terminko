import type { DoctorScheduleRule,CreateDoctorScheduleRulePayload,UpdateDoctorScheduleRulePayload } from "../../types/scheduling/doctorScheduleRule";
import type { CreateDoctorScheduleRuleGroupPayload, DoctorScheduleRuleGroup } from "../../types/scheduling/doctorScheduleRuleGroup";
import api from "../api";

const doctorBasePath = (doctorId: number) => `/doctors/${doctorId}`;
const ruleGroupsPath = (doctorId: number) => `${doctorBasePath(doctorId)}/schedule-rule-groups`;
const rulesPath = (doctorId: number) => `${doctorBasePath(doctorId)}/schedule-rules`;
const rulePath = (doctorId: number, ruleId: number) => `${rulesPath(doctorId)}/${ruleId}`;

export const scheduleRuleService = {
    getRuleGroups(doctorId: number): Promise<{content:DoctorScheduleRuleGroup[]}> {
        return api.get(ruleGroupsPath(doctorId)).then((r) => r.data);
    },

    createRuleGroup(doctorId: number, payload: CreateDoctorScheduleRuleGroupPayload): Promise<DoctorScheduleRuleGroup> {
        return api.post(ruleGroupsPath(doctorId), payload).then((r) => r.data);
    },

    getRules(doctorId: number): Promise<DoctorScheduleRule[]> {
        return api.get(rulesPath(doctorId)).then((r) => r.data);
    },

    createRule(doctorId: number, payload: CreateDoctorScheduleRulePayload): Promise<DoctorScheduleRule> {
        return api.post(rulesPath(doctorId), payload).then((r) => r.data);
    },

    updateRule(doctorId: number, ruleId: number, payload: UpdateDoctorScheduleRulePayload): Promise<DoctorScheduleRule> {
        return api.put(rulePath(doctorId, ruleId), payload).then((r) => r.data);
    },

    deleteRule(doctorId: number, ruleId: number): Promise<void> {
        return api.delete(rulePath(doctorId, ruleId)).then((r) => r.data);
    },


}