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
  utcOffsetMinutes?: number;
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
  const startsAt = appointmentStartsAtIso(values, zone);
  if (!startsAt) throw new Error("Choose a valid appointment time and UTC offset.");
  return {
    doctorId,
    startsAt,
    durationMinutes: values.durationMinutes,
    patientName: normalizeOptional(values.patientName),
    patientPhone: normalizeOptional(values.patientPhone),
    patientEmail: normalizeOptional(values.patientEmail),
    reason: normalizeOptional(values.reason),
    status: "CONFIRMED",
    idempotencyKey: values.idempotencyKey,
  };
}

type AppointmentTime = Pick<AppointmentFormValues, "localDate" | "startTime" | "utcOffsetMinutes">;

export function appointmentStartOptions(values: AppointmentTime, zone: string): DateTime[] {
  const local = `${values.localDate}T${normalizeTime(values.startTime)}`;
  const start = DateTime.fromISO(local, { zone });
  if (!start.isValid || start.toFormat("yyyy-MM-dd'T'HH:mm:ss") !== local
      || start.minute % 15 !== 0 || start.second !== 0 || start.millisecond !== 0) return [];
  return start.getPossibleOffsets().sort((a, b) => a.toMillis() - b.toMillis());
}

function appointmentStart(values: AppointmentTime, zone: string) {
  const options = appointmentStartOptions(values, zone);
  return options.length === 1 ? options[0] : options.find((option) => option.offset === values.utcOffsetMinutes);
}

export function appointmentStartsAtIso(values: AppointmentTime, zone: string) {
  return appointmentStart(values, zone)?.toISO() ?? null;
}

export function appointmentEndsAtIso(values: AppointmentTime & Pick<AppointmentFormValues, "durationMinutes">, zone: string) {
  return appointmentStart(values, zone)?.plus({ minutes: values.durationMinutes }).toISO() ?? null;
}

export function validateAppointmentForm(values: AppointmentFormValues, zone = "Europe/Zagreb") {
  if (!values.localDate || !values.startTime) {
    return "Choose an appointment date and start time.";
  }

  const options = appointmentStartOptions(values, zone);
  if (options.length === 0) return "Choose an existing local time on a 15-minute boundary.";
  if (!appointmentStartsAtIso(values, zone)) return "This time occurs twice. Choose the UTC offset for the appointment.";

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
