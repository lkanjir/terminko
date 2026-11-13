import type { CallStatus } from "../../types/calls/call";

export const callStatuses = {
    CREATED: { label: "Created", tone: "neutral" },
    IN_PROGRESS: { label: "In progress", tone: "info" },
    COMPLETED: { label: "Completed", tone: "success" },
    FAILED: { label: "Failed", tone: "danger" },
    MISSED: { label: "Missed", tone: "warning" },
} as const satisfies Record<CallStatus, { label: string; tone: string }>;
