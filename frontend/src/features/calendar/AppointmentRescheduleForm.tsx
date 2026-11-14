import { useState, type FormEvent } from "react";
import { isAxiosError } from "axios";
import { DateTime } from "luxon";
import { useRescheduleAppointment } from "../../hooks/scheduling/useAppointments";
import { useAvailability } from "../../hooks/scheduling/useAvailability";
import type { Doctor } from "../../types/doctor";
import type { Appointment } from "../../types/scheduling/appointment";
import { appointmentUpdateError, buildReschedulePayload } from "./appointmentUpdates";
import { isAppointmentDurationValid } from "./appointmentForms";

type Props = {
  appointment: Appointment;
  doctors: Doctor[];
  onSaved: (appointment: Appointment) => void;
  onCancel: () => void;
};

const fieldClass = "rounded border border-slate-300 px-3 py-2";

export function AppointmentRescheduleForm({ appointment, doctors, onSaved, onCancel }: Props) {
  const targets = doctors.filter((doctor) => doctor.isActive);
  const originalDoctor = targets.find((doctor) => doctor.id === appointment.doctorId);
  const initialStart = DateTime.fromISO(appointment.startsAt, { zone: originalDoctor?.timeZone ?? targets[0]?.timeZone });
  const [doctorId, setDoctorId] = useState(originalDoctor?.id ?? targets[0]?.id ?? 0);
  const [localDate, setLocalDate] = useState(initialStart.toISODate() ?? "");
  const [startTime, setStartTime] = useState(initialStart.toFormat("HH:mm"));
  const [duration, setDuration] = useState(() => String(
    (Date.parse(appointment.endsAt) - Date.parse(appointment.startsAt)) / 60_000,
  ));
  const [slot, setSlot] = useState<string | null>(appointment.startsAt);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const reschedule = useRescheduleAppointment(appointment.id);
  const target = targets.find((doctor) => doctor.id === doctorId);
  const canReschedule = appointment.status === "PENDING" || appointment.status === "CONFIRMED";
  const date = DateTime.fromISO(localDate, { zone: target?.timeZone }).startOf("day");
  const availability = useAvailability({
    doctorId: target?.id,
    from: date.toISO(),
    to: date.plus({ days: 1 }).toISO(),
    durationMinutes: Number(duration),
    limit: 200,
    enabled: !!target && canReschedule && isAppointmentDurationValid(Number(duration)),
  });

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    if (!target || !canReschedule || reschedule.isPending) {
      return;
    }

    const payload = buildReschedulePayload({
      doctorId: target.id,
      zone: target.timeZone,
      localDate,
      startTime,
      durationMinutes: Number(duration),
      selectedSlot: slot,
    });
    if (!payload) {
      setErrorMessage("Enter an existing local time on a 15-minute boundary and a duration from 5 to 240 minutes in 5-minute steps. If the time occurs twice, select its UTC offset from Available times.");
      return;
    }

    setErrorMessage(null);
    try {
      const updated = await reschedule.mutateAsync(payload);
      if (form.isConnected) {
        onSaved(updated);
      }
    } catch (error) {
      const message = appointmentUpdateError(error, "Could not reschedule the appointment.");
      setErrorMessage(isAxiosError(error) && error.response?.status === 409
        ? `${message} Review the refreshed availability and choose a different time.`
        : message);
    }
  }

  return (
    <form className="grid gap-3 border-t border-slate-200 pt-4 text-sm" onSubmit={(event) => void handleSubmit(event)}>
      <h3 className="font-semibold">Reschedule appointment</h3>
      <fieldset disabled={reschedule.isPending || !canReschedule} className="grid gap-3">
        <label className="grid gap-1">
          Doctor
          <select className={fieldClass} value={doctorId} required onChange={(event) => {
            setDoctorId(Number(event.target.value));
            setSlot(null);
            setErrorMessage(null);
          }}>
            {!target && <option value={doctorId}>Select an active doctor</option>}
            {targets.map((doctor) => <option key={doctor.id} value={doctor.id}>{doctor.fullName}</option>)}
          </select>
        </label>
        <p className="text-xs text-slate-600">{target ? `Date and time use ${target.timeZone}.` : "Choose an active doctor to reschedule."}</p>
        <div className="grid grid-cols-2 gap-3">
          <label className="grid gap-1">
            New date
            <input type="date" value={localDate} onChange={(event) => {
              setLocalDate(event.target.value);
              setSlot(null);
              setErrorMessage(null);
            }} required className={fieldClass} />
          </label>
          <label className="grid gap-1">
            New start time
            <input type="time" value={startTime} onChange={(event) => {
              setStartTime(event.target.value);
              setSlot(null);
              setErrorMessage(null);
            }} step={900} required className={fieldClass} />
          </label>
        </div>
        <label className="grid gap-1">
          Duration (minutes)
          <input type="number" value={duration} onChange={(event) => {
            setDuration(event.target.value);
            setErrorMessage(null);
          }} min={5} max={240} step={5} required className={fieldClass} />
        </label>
        {target && (
          <label className="grid gap-1">
            Available times
            <select
              className={fieldClass}
              value={availability.data?.some((item) => item.startsAt === slot) ? slot ?? "" : ""}
              onChange={(event) => {
                const nextSlot = event.target.value;
                setSlot(nextSlot || null);
                setErrorMessage(null);
                if (nextSlot) {
                  setStartTime(DateTime.fromISO(nextSlot, { zone: target.timeZone }).toFormat("HH:mm"));
                }
              }}
            >
              <option value="">Choose a time or enter it above</option>
              {availability.data?.map((item) => {
                const starts = DateTime.fromISO(item.startsAt, { zone: target.timeZone });
                return <option key={item.startsAt} value={item.startsAt}>{starts.toFormat("HH:mm ZZZZ")}</option>;
              })}
            </select>
            {availability.isFetching && <span role="status" className="text-xs text-slate-600">Checking availability…</span>}
            {availability.isError && <span className="text-xs text-red-700">Could not load available times.</span>}
            {availability.isSuccess && availability.data.length === 0 && <span className="text-xs text-slate-600">No available times listed for this date and duration.</span>}
          </label>
        )}
      </fieldset>
      {!canReschedule && <p role="status" className="text-amber-800">Only pending or confirmed appointments can be rescheduled.</p>}
      {errorMessage && <p role="alert" className="text-red-700">{errorMessage}</p>}
      <div className="flex flex-wrap gap-2">
        <button type="submit" disabled={!target || !canReschedule || reschedule.isPending} className="rounded bg-blue-600 px-3 py-2 font-semibold text-white disabled:opacity-50">
          {reschedule.isPending ? "Saving…" : "Save new time"}
        </button>
        <button type="button" disabled={reschedule.isPending} onClick={onCancel} className="rounded border border-slate-300 px-3 py-2">
          Cancel reschedule
        </button>
      </div>
    </form>
  );
}
