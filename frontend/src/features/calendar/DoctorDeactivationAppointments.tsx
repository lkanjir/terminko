import { useState } from "react";
import { Link } from "react-router-dom";
import { DateTime } from "luxon";
import { useAppointments } from "../../hooks/scheduling/useAppointments";
import type { Doctor } from "../../types/doctor";
import type { Appointment } from "../../types/scheduling/appointment";
import { statusLabel } from "./appointmentForms";

// The endpoint requires an upper bound, while deactivation checks all future appointments.
const futureRangeEnd = "9999-12-31T23:59:59Z";

type Props = {
  doctor: Doctor;
  onSelect: (appointment: Appointment) => void;
};

export function DoctorDeactivationAppointments({ doctor, onSelect }: Props) {
  const [from] = useState(() => new Date().toISOString());
  const range = { doctorId: doctor.id, from, to: futureRangeEnd };
  const pending = useAppointments({ ...range, status: "PENDING" });
  const confirmed = useAppointments({ ...range, status: "CONFIRMED" });
  const isLoading = pending.isLoading || confirmed.isLoading;
  const failed = pending.isError || confirmed.isError;
  const appointments = [...(pending.data ?? []), ...(confirmed.data ?? [])]
    .sort((first, second) => Date.parse(first.startsAt) - Date.parse(second.startsAt));

  return (
    <section className="grid justify-items-start gap-3 rounded-lg border border-amber-200 bg-amber-50 p-4 text-sm text-slate-800">
      <h2 className="text-base font-semibold">Appointments blocking deactivation for {doctor.fullName}</h2>
      {isLoading && <p role="status">Loading pending and confirmed appointments…</p>}
      {failed && (
        <>
          <p role="alert" className="text-red-700">Could not load all appointments. Try again before deactivating.</p>
          <button
            type="button"
            className="font-semibold text-blue-700 underline disabled:text-slate-500"
            disabled={pending.isFetching || confirmed.isFetching}
            onClick={() => void Promise.all([pending.refetch(), confirmed.refetch()])}
          >
            Reload appointments
          </button>
        </>
      )}
      {!isLoading && !failed && appointments.length === 0 && <p>No pending or confirmed appointments remain. You can retry deactivation.</p>}
      {appointments.length > 0 && (
        <>
          <p>Select an appointment to open its details and resolve it before deactivating the doctor.</p>
          <ul className="grid max-h-72 w-full gap-2 overflow-auto">
            {appointments.map((appointment) => (
              <li key={appointment.id}>
                <button
                  type="button"
                  className="flex w-full flex-wrap justify-between gap-x-3 rounded border border-amber-200 bg-white px-3 py-2 text-left hover:border-blue-500"
                  onClick={() => onSelect(appointment)}
                >
                  <span className="font-semibold">{appointment.patientName || `Appointment #${appointment.id}`}</span>
                  <span>{DateTime.fromISO(appointment.startsAt).setZone(doctor.timeZone).toLocaleString(DateTime.DATETIME_MED)} · {statusLabel(appointment.status)}</span>
                </button>
              </li>
            ))}
          </ul>
        </>
      )}
      <Link to="/doctors" className="font-semibold text-blue-700 underline">Back to doctors</Link>
    </section>
  );
}
