import { isAxiosError } from "axios";
import { DateTime } from "luxon";
import type { RescheduleAppointmentPayload, UpdateAppointmentDetailsPayload } from "../../types/scheduling/appointment";
import { isAppointmentDurationValid } from "./appointmentForms";

export function appointmentUpdateError(error: unknown, fallback: string) {
  if (isAxiosError<{ message?: string; fieldErrors?: Record<string, string> }>(error)) {
    const data = error.response?.data;
    const fields = Object.values(data?.fieldErrors ?? {}).join(" ");
    return fields || data?.message || fallback;
  }
  return fallback;
}

export function buildAppointmentDetailsPayload(values: {
  patientName: string;
  patientPhone: string;
  patientEmail: string;
  reason: string;
}): UpdateAppointmentDetailsPayload {
  return {
    patientName: values.patientName.trim() || null,
    patientPhone: values.patientPhone.trim() || null,
    patientEmail: values.patientEmail.trim() || null,
    reason: values.reason.trim() || null,
  };
}

export function buildReschedulePayload({
  doctorId,
  zone,
  localDate,
  startTime,
  durationMinutes,
  selectedSlot,
}: {
  doctorId: number;
  zone: string;
  localDate: string;
  startTime: string;
  durationMinutes: number;
  selectedSlot: string | null;
}): RescheduleAppointmentPayload | null {
  const local = `${localDate}T${startTime}`;
  const startsAt = selectedSlot ? DateTime.fromISO(selectedSlot, { zone }) : DateTime.fromISO(local, { zone });
  if (!isAppointmentDurationValid(durationMinutes) || startsAt.toFormat("yyyy-MM-dd'T'HH:mm") !== local
      || (!selectedSlot && startsAt.getPossibleOffsets().length !== 1)
      || startsAt.minute % 15 !== 0 || startsAt.second !== 0 || startsAt.millisecond !== 0) {
    return null;
  }
  return { doctorId, startsAt: startsAt.toISO()!, durationMinutes };
}
