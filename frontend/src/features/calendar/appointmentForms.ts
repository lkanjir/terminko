import { DateTime } from "luxon";
import type { CreateAppointmentPayload, AppointmentStatus } from "../../types/scheduling/appointment";

export type AppointmentFormValues = {
  localDate: string;
  startTime: string;
  durationMinutes: number;
  patientName: string;
  patientPhone: string;
  patientEmail: string;
  reason: string;
  idempotencyKey: string;
};

export type AppointmentStatusAction = {
  status: AppointmentStatus;
  label: string;
};

const DEFAULT_START_TIME = "09:00";

export function emptyAppointmentFormValues(localDate: string, durationMinutes: number): AppointmentFormValues {
  return {
    localDate,
    startTime: DEFAULT_START_TIME,
    durationMinutes,
    patientName: "",
    patientPhone: "",
    patientEmail: "",
    reason: "",
    idempotencyKey: createAppointmentIdempotencyKey(),
  };
}

export function buildAppointmentPayload(values: AppointmentFormValues, doctorId: number, zone: string): CreateAppointmentPayload {
  return {
    doctorId,
    startsAt: appointmentStartsAtIso(values, zone),
    durationMinutes: values.durationMinutes,
    patientName: normalizeOptional(values.patientName),
    patientPhone: normalizeOptional(values.patientPhone),
    patientEmail: normalizeOptional(values.patientEmail),
    reason: normalizeOptional(values.reason),
    status: "CONFIRMED",
    idempotencyKey: values.idempotencyKey,
  };
}

export function appointmentStartsAtIso(values: Pick<AppointmentFormValues, "localDate" | "startTime">, zone: string) {
  const startsAt = DateTime.fromISO(`${values.localDate}T${normalizeTime(values.startTime)}`, { zone });
  return startsAt.toISO() ?? `${values.localDate}T${normalizeTime(values.startTime)}`;
}

export function appointmentEndsAtIso(values: Pick<AppointmentFormValues, "localDate" | "startTime" | "durationMinutes">, zone: string) {
  const startsAt = DateTime.fromISO(`${values.localDate}T${normalizeTime(values.startTime)}`, { zone });
  return startsAt.plus({ minutes: values.durationMinutes }).toISO() ?? `${values.localDate}T${normalizeTime(values.startTime)}`;
}

export function validateAppointmentForm(values: AppointmentFormValues) {
  if (!values.localDate || !values.startTime) {
    return "Choose an appointment date and start time.";
  }

  if (!isAppointmentDurationValid(values.durationMinutes)) {
    return "Duration must be between 5 and 240 minutes and divisible by 5.";
  }

  if (!normalizeOptional(values.patientName) && !normalizeOptional(values.patientPhone)) {
    return "Enter a patient name or phone number.";
  }

  return null;
}

export function isAppointmentDurationValid(durationMinutes: number) {
  return Number.isInteger(durationMinutes) && durationMinutes >= 5 && durationMinutes <= 240 && durationMinutes % 5 === 0;
}

export function durationFromSelection(start: DateTime, end: DateTime, fallbackMinutes: number) {
  const selectedMinutes = Math.round(end.diff(start, "minutes").minutes);
  if (isAppointmentDurationValid(selectedMinutes)) {
    return selectedMinutes;
  }

  return fallbackMinutes;
}

export function appointmentStatusActions(status: AppointmentStatus): AppointmentStatusAction[] {
  switch (status) {
    case "PENDING":
      return [
        { status: "CONFIRMED", label: "Confirm" },
        { status: "CANCELLED", label: "Cancel" },
      ];
    case "CONFIRMED":
      return [
        { status: "CANCELLED", label: "Cancel" },
        { status: "COMPLETED", label: "Complete" },
        { status: "NO_SHOW", label: "No-show" },
      ];
    case "CANCELLED":
    case "COMPLETED":
    case "NO_SHOW":
      return [];
  }
}

export function statusLabel(status: AppointmentStatus) {
  return status
    .split("_")
    .map((part) => part[0] + part.slice(1).toLowerCase())
    .join(" ");
}

export function createAppointmentIdempotencyKey() {
  const random = globalThis.crypto?.randomUUID?.() ?? `${Date.now()}-${Math.random().toString(36).slice(2)}`;
  return `calendar-${random}`;
}

function normalizeOptional(value: string) {
  const normalized = value.trim();
  return normalized === "" ? undefined : normalized;
}

function normalizeTime(time: string) {
  return time.length === 5 ? `${time}:00` : time;
}
