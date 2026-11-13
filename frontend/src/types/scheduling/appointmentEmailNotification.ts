export type AppointmentEmailType = "CONFIRMED" | "CANCELLED" | "RESCHEDULED" | "REMINDER";
export type AppointmentEmailStatus = "PENDING" | "PROCESSING" | "RETRY" | "SENT" | "FAILED" | "CANCELLED";

export interface AppointmentEmailNotification {
    id: number;
    type: AppointmentEmailType;
    recipientEmail: string;
    status: AppointmentEmailStatus;
    attemptCount: number;
    nextAttemptAt: string | null;
    sentAt: string | null;
    lastError: string | null;
    createdAt: string;
}
