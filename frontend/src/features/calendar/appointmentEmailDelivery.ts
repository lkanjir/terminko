import type { Appointment } from "../../types/scheduling/appointment";
import type { AppointmentEmailNotification } from "../../types/scheduling/appointmentEmailNotification";

const reminderWindowMs = 24 * 60 * 60 * 1_000;
export const emailRefreshInterval = 30_000;

type ReminderAppointment = Pick<Appointment, "startsAt" | "status" | "patientEmail" | "updatedAt">;

export function reminderEligibility(appointment: ReminderAppointment, now: number) {
    if (appointment.status !== "CONFIRMED" || !appointment.patientEmail) return "not-eligible";

    const timeUntilStart = Date.parse(appointment.startsAt) - now;
    if (!Number.isFinite(timeUntilStart) || timeUntilStart <= 0) return "started";
    return timeUntilStart <= reminderWindowMs ? "within-window" : "outside-window";
}

export function shouldRefreshEmailHistory(
    appointment: ReminderAppointment,
    history: AppointmentEmailNotification[] | undefined,
    now: number,
) {
    if (history?.some((email) => ["PENDING", "PROCESSING", "RETRY"].includes(email.status))) {
        return true;
    }

    if (reminderEligibility(appointment, now) !== "within-window") {
        return false;
    }

    // Earlier deliveries may belong to a previous time or recipient. The API exposes history only.
    const appointmentUpdatedAt = Date.parse(appointment.updatedAt);
    return !history?.some((email) => email.type === "REMINDER" && email.status !== "CANCELLED"
        && email.recipientEmail === appointment.patientEmail && Date.parse(email.createdAt) >= appointmentUpdatedAt);
}
