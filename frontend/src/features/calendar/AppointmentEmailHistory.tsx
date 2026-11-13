import { useEffect, useState } from "react";
import { DateTime } from "luxon";
import InfoLabel from "../../components/ui/InfoLabel";
import { useAppointmentEmailNotifications } from "../../hooks/scheduling/useAppointmentEmailNotifications";
import type { Appointment } from "../../types/scheduling/appointment";
import type { AppointmentEmailNotification, AppointmentEmailStatus, AppointmentEmailType } from "../../types/scheduling/appointmentEmailNotification";
import { emailRefreshInterval, reminderEligibility } from "./appointmentEmailDelivery";

const typeLabels: Record<AppointmentEmailType, string> = {
  CONFIRMED: "Confirmation",
  CANCELLED: "Cancellation",
  RESCHEDULED: "Reschedule",
  REMINDER: "Reminder",
};

const statusLabels = {
  PENDING: { label: "Pending", tone: "info" },
  PROCESSING: { label: "Processing", tone: "info" },
  RETRY: { label: "Retry scheduled", tone: "warning" },
  SENT: { label: "Sent", tone: "success" },
  FAILED: { label: "Failed", tone: "danger" },
  CANCELLED: { label: "Cancelled", tone: "neutral" },
} as const satisfies Record<AppointmentEmailStatus, { label: string; tone: string }>;

const reminderMessages = {
  "not-eligible": "A confirmed appointment with a patient email can receive a reminder.",
  "started": "The appointment start time has passed.",
  "outside-window": "The appointment is more than 24 hours away. Reminders are queued after it enters the 24-hour window if email delivery is enabled.",
  "within-window": "This appointment is within the reminder window. The server processes reminders periodically when email delivery is enabled.",
};

function formatTimestamp(value: string | null, zone: string) {
  return value ? DateTime.fromISO(value, { zone }).toLocaleString(DateTime.DATETIME_MED_WITH_SECONDS) : "—";
}

function EmailHistoryRow({ email, zone }: { email: AppointmentEmailNotification; zone: string }) {
  return (
    <li className="grid gap-2 rounded border border-slate-200 bg-white p-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h4 className="font-semibold text-slate-900">{typeLabels[email.type]}</h4>
        <InfoLabel {...statusLabels[email.status]} />
      </div>
      <dl className="grid gap-2 break-words text-xs sm:grid-cols-2">
        <div><dt className="font-medium">Recipient</dt><dd>{email.recipientEmail}</dd></div>
        <div><dt className="font-medium">Attempts</dt><dd>{email.attemptCount}</dd></div>
        <div><dt className="font-medium">Next attempt</dt><dd>{formatTimestamp(email.nextAttemptAt, zone)}</dd></div>
        <div><dt className="font-medium">Sent at</dt><dd>{formatTimestamp(email.sentAt, zone)}</dd></div>
        <div><dt className="font-medium">Created at</dt><dd>{formatTimestamp(email.createdAt, zone)}</dd></div>
        <div><dt className="font-medium">Last error</dt><dd>{email.lastError || "—"}</dd></div>
      </dl>
      {email.status === "CANCELLED" && (
        <p className="text-xs text-slate-600">{email.type === "REMINDER"
          ? "This queued reminder became outdated after the appointment or recipient changed, the appointment was cancelled, or its start time passed."
          : "Delivery was cancelled because the message became outdated."}</p>
      )}
    </li>
  );
}

export function AppointmentEmailHistory({ appointment, zone }: { appointment: Appointment; zone: string }) {
  const [now, setNow] = useState(Date.now);
  const historyQuery = useAppointmentEmailNotifications(appointment, now);
  const history = historyQuery.data ?? [];
  const eligibility = reminderEligibility(appointment, now);
  const latestReminder = history.findLast((email) => email.type === "REMINDER");

  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), emailRefreshInterval);
    return () => window.clearInterval(timer);
  }, []);

  return (
    <section className="grid gap-3 border-t border-slate-200 pt-4 text-sm text-slate-700">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h3 className="font-semibold text-slate-900">Email delivery</h3>
        <button
          type="button"
          onClick={() => {
            setNow(Date.now());
            void historyQuery.refetch();
          }}
          disabled={historyQuery.isFetching}
          className="rounded border border-slate-300 px-2 py-1 font-semibold hover:bg-slate-50 disabled:opacity-50"
        >
          Refresh history
        </button>
      </div>
      <div className="grid gap-1 rounded border border-slate-200 bg-slate-50 p-3 text-xs">
        <h4 className="font-semibold text-slate-900">Reminder</h4>
        <p>Appointment time: {formatTimestamp(appointment.startsAt, zone)} ({zone})</p>
        <p>{reminderMessages[eligibility]}</p>
        {latestReminder ? (
          <p>Latest recorded reminder: <strong>{statusLabels[latestReminder.status].label}</strong> · {latestReminder.recipientEmail}. History can include reminders for earlier appointment times or recipients.</p>
        ) : historyQuery.isSuccess && (
          <p>No reminder is recorded for this appointment yet.</p>
        )}
      </div>
      {historyQuery.isLoading && <p role="status">Loading email history…</p>}
      {historyQuery.isError && <p role="alert" className="text-red-700">Could not load email history. Use Refresh history to try again.</p>}
      {historyQuery.isSuccess && history.length === 0 && <p>No email deliveries recorded.</p>}
      {history.some((email) => email.status === "FAILED") && (
        <p className="rounded border border-red-200 bg-red-50 p-2 text-red-800">Delivery failed. Check the SMTP settings and sender address.</p>
      )}
      {history.length > 0 && (
        <ul aria-label="Email notification history" className="grid gap-2">
          {history.slice().reverse().map((email) => <EmailHistoryRow key={email.id} email={email} zone={zone} />)}
        </ul>
      )}
    </section>
  );
}
