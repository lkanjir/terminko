import { DateTime } from "luxon";
import type { EventInput } from "@fullcalendar/core";
import type { Appointment } from "../../types/scheduling/appointment";
import type { AvailabilitySlot } from "../../types/scheduling/availability";
import type { DoctorScheduleRule } from "../../types/scheduling/doctorScheduleRule";
import type { ScheduleOverride } from "../../types/scheduling/scheduleOverride";
import type { TimeWindow } from "../../types/scheduling/timeWindow";
import { appointmentEndsAtIso, appointmentStartsAtIso, type AppointmentFormValues } from "./appointmentForms";
import { buildWeeklyRrule, resolveRuleDates, type RuleFormValues } from "./calendarForms";

export type CalendarEventKind = "rule" | "override" | "appointment" | "availability" | "draft" | "appointment-draft";

export type TerminkoCalendarEvent = EventInput & {
  rrule?: string;
  duration?: { minutes: number };
  extendedProps: {
    kind: CalendarEventKind;
    sourceId?: number;
    mode?: string;
  };
};

const statusColors = {
  PENDING: { backgroundColor: "#fef3c7", borderColor: "#f59e0b", textColor: "#78350f" },
  CONFIRMED: { backgroundColor: "#dbeafe", borderColor: "#2563eb", textColor: "#1e3a8a" },
  CANCELLED: { backgroundColor: "#fee2e2", borderColor: "#dc2626", textColor: "#7f1d1d" },
  COMPLETED: { backgroundColor: "#dcfce7", borderColor: "#16a34a", textColor: "#14532d" },
  NO_SHOW: { backgroundColor: "#f3f4f6", borderColor: "#6b7280", textColor: "#1f2937" },
} as const;

export function mapRulesToEvents(rules: DoctorScheduleRule[]): TerminkoCalendarEvent[] {
  return rules.flatMap<TerminkoCalendarEvent>((rule) => {
    if (!rule.active) {
      return [];
    }

    const base = {
      title: rule.name,
      backgroundColor: "#2563eb",
      borderColor: "#1d4ed8",
      textColor: "#ffffff",
      extendedProps: {
        kind: "rule" as const,
        sourceId: rule.id,
      },
    };

    if (rule.recurrenceType === "RRULE" && rule.rrule) {
      return [
        {
          ...base,
          id: `rule-${rule.id}`,
          rrule: buildDisplayRrule(rule),
          duration: { minutes: timeWindowDurationMinutes(rule.startTime, rule.endTime, rule.endsNextDay) },
        } satisfies TerminkoCalendarEvent,
      ];
    }

    return rule.dates.map<TerminkoCalendarEvent>((date) => ({
      ...base,
      id: `rule-${rule.id}-${date}`,
      start: toLocalDateTime(date, rule.startTime),
      end: toLocalDateTime(endDateForWindow(date, rule.endsNextDay), rule.endTime),
    }));
  });
}

export function mapDraftRuleToEvents(values: RuleFormValues): TerminkoCalendarEvent[] {
  const base = {
    title: values.name.trim() || "Draft schedule rule",
    backgroundColor: "#0f766e",
    borderColor: "#0d9488",
    textColor: "#ffffff",
    extendedProps: {
      kind: "draft" as const,
    },
  };

  if (values.recurrenceType === "RRULE") {
    if (values.weekdays.length === 0) {
      return [];
    }

    return [
      {
        ...base,
        id: "draft-rule",
        rrule: buildDraftDisplayRrule(values),
        duration: { minutes: timeWindowDurationMinutes(values.startTime, values.endTime, values.endsNextDay) },
      } satisfies TerminkoCalendarEvent,
    ];
  }

  return resolveRuleDates(values).map<TerminkoCalendarEvent>((date, index) => ({
    ...base,
    id: `draft-rule-${date}-${index}`,
    start: toLocalDateTime(date, values.startTime),
    end: toLocalDateTime(endDateForWindow(date, values.endsNextDay), values.endTime),
  }));
}

export function mapOverridesToEvents(overrides: ScheduleOverride[]): TerminkoCalendarEvent[] {
  return overrides.flatMap<TerminkoCalendarEvent>((override) => {
    if (override.mode === "CLOSED") {
      return [
        {
          id: `override-${override.id}-closed-background`,
          title: "Closed",
          start: override.localDate,
          end: plusDays(override.localDate, 1),
          allDay: true,
          display: "background" as const,
          backgroundColor: "#fecaca",
          extendedProps: {
            kind: "override",
            sourceId: override.id,
            mode: override.mode,
          },
        } satisfies TerminkoCalendarEvent,
        {
          id: `override-${override.id}-closed`,
          title: override.reason ? `Closed: ${override.reason}` : "Closed",
          start: override.localDate,
          allDay: true,
          backgroundColor: "#dc2626",
          borderColor: "#b91c1c",
          textColor: "#ffffff",
          extendedProps: {
            kind: "override",
            sourceId: override.id,
            mode: override.mode,
          },
        } satisfies TerminkoCalendarEvent,
      ];
    }

    return override.windows.map<TerminkoCalendarEvent>((window, index) => ({
      id: `override-${override.id}-${index}`,
      title: `${override.mode === "REPLACE" ? "Override" : "Extra"}${override.reason ? `: ${override.reason}` : ""}`,
      start: toLocalDateTime(override.localDate, window.startTime),
      end: toLocalDateTime(endDateForWindow(override.localDate, window.endsNextDay), window.endTime),
      backgroundColor: override.mode === "REPLACE" ? "#7c3aed" : "#059669",
      borderColor: override.mode === "REPLACE" ? "#6d28d9" : "#047857",
      textColor: "#ffffff",
      extendedProps: {
        kind: "override",
        sourceId: override.id,
        mode: override.mode,
      },
    }));
  });
}

export function mapAppointmentsToEvents(appointments: Appointment[]): TerminkoCalendarEvent[] {
  return appointments.map((appointment) => ({
    id: `appointment-${appointment.id}`,
    title: appointment.patientName ?? appointment.status,
    start: appointment.startsAt,
    end: appointment.endsAt,
    ...statusColors[appointment.status],
    extendedProps: {
      kind: "appointment",
      sourceId: appointment.id,
    },
  }));
}

export function mapDraftAppointmentToEvents(values: AppointmentFormValues, zone: string): TerminkoCalendarEvent[] {
  if (!values.localDate || !values.startTime || !Number.isFinite(values.durationMinutes) || values.durationMinutes <= 0) {
    return [];
  }
  const start = appointmentStartsAtIso(values, zone);
  const end = appointmentEndsAtIso(values, zone);
  if (!start || !end) return [];

  return [
    {
      id: "appointment-draft",
      title: values.patientName.trim() || "New appointment",
      start,
      end,
      backgroundColor: "#f97316",
      borderColor: "#ea580c",
      textColor: "#ffffff",
      extendedProps: {
        kind: "appointment-draft",
      },
    } satisfies TerminkoCalendarEvent,
  ];
}

export function mapAvailabilityToEvents(slots: AvailabilitySlot[]): TerminkoCalendarEvent[] {
  return mergeAvailabilitySlots(slots).map<TerminkoCalendarEvent>((window, index) => ({
    id: `availability-${window.doctorId}-${window.startsAt}-${index}`,
    title: "",
    start: window.startsAt,
    end: window.endsAt,
    display: "background" as const,
    backgroundColor: "#bbf7d0",
    extendedProps: {
      kind: "availability",
    },
  }));
}

function mergeAvailabilitySlots(slots: AvailabilitySlot[]) {
  const sortedSlots = [...slots].sort((a, b) => {
    const doctorDelta = a.doctorId - b.doctorId;
    return doctorDelta || isoMillis(a.startsAt) - isoMillis(b.startsAt) || isoMillis(a.endsAt) - isoMillis(b.endsAt);
  });

  return sortedSlots.reduce<Array<Pick<AvailabilitySlot, "doctorId" | "startsAt" | "endsAt">>>((windows, slot) => {
    const last = windows.at(-1);
    const slotStart = isoMillis(slot.startsAt);
    const slotEnd = isoMillis(slot.endsAt);

    if (!last || last.doctorId !== slot.doctorId || slotStart > isoMillis(last.endsAt)) {
      windows.push({
        doctorId: slot.doctorId,
        startsAt: slot.startsAt,
        endsAt: slot.endsAt,
      });
      return windows;
    }

    if (slotEnd > isoMillis(last.endsAt)) {
      last.endsAt = slot.endsAt;
    }

    return windows;
  }, []);
}

export function toVisibleRange(start: Date, end: Date, zone: string) {
  const startDate = DateTime.fromJSDate(start).setZone(zone);
  const endDate = DateTime.fromJSDate(end).setZone(zone);

  return {
    fromDate: startDate.toISODate() ?? startDate.toFormat("yyyy-MM-dd"),
    toDate: endDate.minus({ days: 1 }).toISODate() ?? endDate.minus({ days: 1 }).toFormat("yyyy-MM-dd"),
    fromDateTime: startDate.toISO() ?? startDate.toString(),
    toDateTime: endDate.toISO() ?? endDate.toString(),
  };
}

function buildDisplayRrule(rule: DoctorScheduleRule) {
  const normalizedRrule = stripRrulePrefix(rule.rrule ?? "");
  const until = rule.untilDate ? `;UNTIL=${toBasicDateTime(rule.untilDate, "23:59:59")}` : "";
  return `DTSTART:${toBasicDateTime(rule.dtstartDate, rule.startTime)}\nRRULE:${normalizedRrule}${until}`;
}

function buildDraftDisplayRrule(values: RuleFormValues) {
  const until = values.untilDate ? `;UNTIL=${toBasicDateTime(values.untilDate, "23:59:59")}` : "";
  return `DTSTART:${toBasicDateTime(values.dtstartDate, values.startTime)}\nRRULE:${buildWeeklyRrule(values.weekdays)}${until}`;
}

function stripRrulePrefix(rrule: string) {
  return rrule.trim().replace(/^RRULE:/i, "");
}

function toBasicDateTime(localDate: string, time: string) {
  return `${localDate.replaceAll("-", "")}T${normalizeTime(time).replaceAll(":", "")}`;
}

function toLocalDateTime(localDate: string, time: string) {
  return `${localDate}T${normalizeTime(time)}`;
}

function normalizeTime(time: string) {
  return time.length === 5 ? `${time}:00` : time;
}

function endDateForWindow(localDate: string, endsNextDay: boolean) {
  return endsNextDay ? plusDays(localDate, 1) : localDate;
}

function plusDays(localDate: string, days: number) {
  return DateTime.fromISO(localDate).plus({ days }).toISODate() ?? localDate;
}

function isoMillis(value: string) {
  const millis = DateTime.fromISO(value).toMillis();
  return Number.isFinite(millis) ? millis : 0;
}

function timeWindowDurationMinutes(startTime: string, endTime: string, endsNextDay: boolean) {
  const start = minutesFromMidnight(startTime);
  const end = minutesFromMidnight(endTime) + (endsNextDay ? 24 * 60 : 0);
  return end - start;
}

function minutesFromMidnight(time: string) {
  const [hours = "0", minutes = "0"] = time.split(":");
  return Number(hours) * 60 + Number(minutes);
}

export function normalizeWindow(window: TimeWindow): TimeWindow {
  return {
    startTime: window.startTime,
    endTime: window.endTime,
    endsNextDay: window.endsNextDay,
  };
}
