import { DateTime } from "luxon";
import type { DoctorScheduleRulePayload, ScheduleRecurrenceType } from "../../types/scheduling/doctorScheduleRule";

export const WEEKDAY_OPTIONS = [
  { value: "MO", label: "Mon" },
  { value: "TU", label: "Tue" },
  { value: "WE", label: "Wed" },
  { value: "TH", label: "Thu" },
  { value: "FR", label: "Fri" },
  { value: "SA", label: "Sat" },
  { value: "SU", label: "Sun" },
] as const;

export type WeekdayCode = (typeof WEEKDAY_OPTIONS)[number]["value"];

const weekdayByIsoNumber: Record<number, WeekdayCode> = {
  1: "MO",
  2: "TU",
  3: "WE",
  4: "TH",
  5: "FR",
  6: "SA",
  7: "SU",
};

export type RuleFormValues = {
  name: string;
  groupId: string;
  recurrenceType: ScheduleRecurrenceType;
  dtstartDate: string;
  untilDate: string;
  weekdays: WeekdayCode[];
  dates: string[];
  startTime: string;
  endTime: string;
  endsNextDay: boolean;
};

export function weekdayForDate(localDate: string, zone: string): WeekdayCode {
  const weekday = DateTime.fromISO(localDate, { zone }).weekday;
  return weekdayByIsoNumber[weekday] ?? "MO";
}

export function buildWeeklyRrule(weekdays: WeekdayCode[]) {
  const uniqueDays = WEEKDAY_OPTIONS.map((option) => option.value).filter((day) => weekdays.includes(day));
  return `FREQ=WEEKLY;BYDAY=${uniqueDays.join(",")}`;
}

export function buildRulePayload(values: RuleFormValues): DoctorScheduleRulePayload {
  const groupId = values.groupId === "" ? null : Number(values.groupId);

  if (values.recurrenceType === "RRULE") {
    return {
      name: values.name.trim(),
      groupId,
      recurrenceType: "RRULE",
      dtstartDate: values.dtstartDate,
      untilDate: values.untilDate || null,
      rrule: buildWeeklyRrule(values.weekdays),
      startTime: values.startTime,
      endTime: values.endTime,
      endsNextDay: values.endsNextDay,
    };
  }

  return {
    name: values.name.trim(),
    groupId,
    recurrenceType: "DATES",
    dtstartDate: values.dtstartDate,
    untilDate: values.untilDate || null,
    rrule: null,
    dates: values.dates,
    startTime: values.startTime,
    endTime: values.endTime,
    endsNextDay: values.endsNextDay,
  };
}

export function emptyRuleFormValues(date: string, zone: string): RuleFormValues {
  return {
    name: "Working hours",
    groupId: "",
    recurrenceType: "RRULE",
    dtstartDate: date,
    untilDate: "",
    weekdays: [weekdayForDate(date, zone)],
    dates: [date],
    startTime: "09:00",
    endTime: "17:00",
    endsNextDay: false,
  };
}
