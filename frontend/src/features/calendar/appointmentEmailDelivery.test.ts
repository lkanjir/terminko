import { describe, expect, it } from "vitest";
import type { AppointmentEmailNotification } from "../../types/scheduling/appointmentEmailNotification";
import { reminderEligibility, shouldRefreshEmailHistory } from "./appointmentEmailDelivery";

const now = Date.parse("2026-05-25T10:00:00Z");
const appointment = {
    status: "CONFIRMED" as const,
    startsAt: "2026-05-26T10:00:00Z",
    updatedAt: "2026-05-25T09:00:00Z",
    patientEmail: "patient@example.com",
};

const reminder: AppointmentEmailNotification = {
    id: 1,
    type: "REMINDER",
    status: "SENT",
    recipientEmail: "patient@example.com",
    attemptCount: 1,
    nextAttemptAt: null,
    sentAt: "2026-05-25T09:30:00Z",
    lastError: null,
    createdAt: "2026-05-25T09:30:00Z",
};

describe("appointment reminder refresh", () => {
    it("enters the reminder window exactly 24 hours before the start", () => {
        expect(reminderEligibility(appointment, now - 1)).toBe("outside-window");
        expect(reminderEligibility(appointment, now)).toBe("within-window");
        expect(reminderEligibility(appointment, Date.parse(appointment.startsAt))).toBe("started");
    });

    it("refreshes pending delivery even when there are no eligible reminders", () => {
        const cancelled = { ...appointment, status: "CANCELLED" as const };
        expect(shouldRefreshEmailHistory(cancelled, [{ ...reminder, status: "RETRY", type: "CANCELLED" }], now)).toBe(true);
        expect(shouldRefreshEmailHistory(cancelled, [], now)).toBe(false);
    });

    it("keeps checking for eligible reminders after a change to the appointment or recipient", () => {
        expect(shouldRefreshEmailHistory(appointment, [reminder], now)).toBe(false);
        expect(shouldRefreshEmailHistory(appointment, [], now)).toBe(true);
        expect(shouldRefreshEmailHistory(appointment, [{ ...reminder, status: "CANCELLED" }], now)).toBe(true);
        expect(shouldRefreshEmailHistory(appointment, [{ ...reminder, recipientEmail: "old@example.com" }], now)).toBe(true);
        expect(shouldRefreshEmailHistory({ ...appointment, updatedAt: "2026-05-25T09:45:00Z" }, [reminder], now)).toBe(true);
    });
});
