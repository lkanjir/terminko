import { useState, type FormEvent } from "react";
import type { Appointment } from "../../types/scheduling/appointment";
import { useUpdateAppointmentDetails } from "../../hooks/scheduling/useAppointments";
import { appointmentUpdateError, buildAppointmentDetailsPayload } from "./appointmentUpdates";

type Props = {
  appointment: Appointment;
  onSaved: (appointment: Appointment) => void;
  onCancel: () => void;
};

const fieldClass = "rounded border border-slate-300 px-3 py-2";

export function AppointmentDetailsEditor({ appointment, onSaved, onCancel }: Props) {
  const updateDetails = useUpdateAppointmentDetails(appointment.id);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = new FormData(form);
    setErrorMessage(null);
    try {
      const updated = await updateDetails.mutateAsync(buildAppointmentDetailsPayload({
        patientName: String(values.get("patientName") ?? ""),
        patientPhone: String(values.get("patientPhone") ?? ""),
        patientEmail: String(values.get("patientEmail") ?? ""),
        reason: String(values.get("reason") ?? ""),
      }));
      if (form.isConnected) {
        onSaved(updated);
      }
    } catch (error) {
      setErrorMessage(appointmentUpdateError(error, "Could not update the appointment details."));
    }
  }

  return (
    <form className="grid gap-3 border-t border-slate-200 pt-4 text-sm" onSubmit={(event) => void handleSubmit(event)}>
      <h3 className="font-semibold">Edit patient details</h3>
      <fieldset disabled={updateDetails.isPending} className="grid gap-3">
        <label className="grid gap-1">
          Patient name
          <input name="patientName" defaultValue={appointment.patientName ?? ""} maxLength={200} className={fieldClass} />
        </label>
        <label className="grid gap-1">
          Patient phone
          <input name="patientPhone" type="tel" defaultValue={appointment.patientPhone ?? ""} maxLength={100} className={fieldClass} />
        </label>
        <label className="grid gap-1">
          Patient email
          <input name="patientEmail" type="email" defaultValue={appointment.patientEmail ?? ""} maxLength={320} className={fieldClass} />
        </label>
        <label className="grid gap-1">
          Reason
          <textarea name="reason" defaultValue={appointment.reason ?? ""} maxLength={1000} rows={3} className={fieldClass} />
        </label>
      </fieldset>
      <p className="text-xs text-slate-600">Leave a field empty to clear it.</p>
      {appointment.status === "CONFIRMED" && (
        <p className="text-xs text-slate-600">A new email address receives the appointment confirmation when email delivery is configured.</p>
      )}
      {errorMessage && <p role="alert" className="text-red-700">{errorMessage}</p>}
      <div className="flex flex-wrap gap-2">
        <button type="submit" disabled={updateDetails.isPending} className="rounded bg-blue-600 px-3 py-2 font-semibold text-white disabled:opacity-50">
          {updateDetails.isPending ? "Saving…" : "Save details"}
        </button>
        <button type="button" disabled={updateDetails.isPending} onClick={onCancel} className="rounded border border-slate-300 px-3 py-2">
          Cancel edit
        </button>
      </div>
    </form>
  );
}
