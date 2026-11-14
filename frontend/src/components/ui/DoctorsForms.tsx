import { useState } from "react";
import type { Doctor } from "../../types/doctor";
import type { Specialization } from "../../types/specialization";
import { apiErrorMessage } from "../../services/apiError";

type DoctorsFormProps = {
  mode: string;
  initialData?: Doctor | null;
  specializationOptions: Specialization[];
  onSubmit: (data: DoctorsFormData) => Promise<void>;
  onCancel: () => void;
};

export type DoctorsFormData = {
  fullName: string;
  specializationIds: number[];
  address: string;
  email: string;
  phoneNumber: string;
  defaultAppointmentMinutes: number;
  timeZone: string;
};

const timeZoneOptions = ["Europe/Zagreb", "Europe/London", "Europe/Berlin", "UTC"];

function initialFormData(initialData?: Doctor | null): DoctorsFormData {
  return {
    fullName: initialData?.fullName || "",
    specializationIds: initialData?.specializations.map((specialization) => specialization.id) ?? [],
    address: initialData?.address || "",
    email: initialData?.email || "",
    phoneNumber: initialData?.phoneNumber || "",
    defaultAppointmentMinutes: initialData?.defaultAppointmentMinutes ?? 30,
    timeZone: initialData?.timeZone || "Europe/Zagreb",
  };
}

export default function DoctorsForm({ mode, initialData, specializationOptions, onSubmit, onCancel }: DoctorsFormProps) {
  const [formData, setFormData] = useState<DoctorsFormData>(() => initialFormData(initialData));
  const [pending, setPending] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  function handleTextChange(event: React.ChangeEvent<HTMLInputElement>) {
    const { name, value } = event.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  }

  function handleNumberChange(event: React.ChangeEvent<HTMLInputElement>) {
    setFormData((prev) => ({ ...prev, defaultAppointmentMinutes: Number(event.target.value) }));
  }

  function handleSelectChange(event: React.ChangeEvent<HTMLSelectElement>) {
    setFormData((prev) => ({ ...prev, timeZone: event.target.value }));
  }

  function handleSpecializationToggle(specializationId: number) {
    setFormData((prev) => ({
      ...prev,
      specializationIds: prev.specializationIds.includes(specializationId)
        ? prev.specializationIds.filter((id) => id !== specializationId)
        : [...prev.specializationIds, specializationId],
    }));
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (pending) return;
    setPending(true);
    setErrorMessage(null);
    try { await onSubmit(formData); }
    catch (error) { setErrorMessage(apiErrorMessage(error, "Could not save the doctor.")); }
    finally { setPending(false); }
  }

  return (
    <form className="space-y-4 py-4" onSubmit={(event) => void handleSubmit(event)}>
      {errorMessage && <p role="alert" className="text-sm text-red-700">{errorMessage}</p>}
      <fieldset disabled={pending} className="space-y-4">
      <label htmlFor="fullName" className="grid gap-1 text-sm font-medium text-gray-700">
        Full name
        <input
          type="text"
          name="fullName"
          id="fullName"
          value={formData.fullName}
          onChange={handleTextChange}
          className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
          placeholder="Npr. Dr. Ana Horvat"
          required
        />
      </label>

      <label htmlFor="address" className="grid gap-1 text-sm font-medium text-gray-700">
        Address
        <input
          type="text"
          name="address"
          id="address"
          value={formData.address}
          onChange={handleTextChange}
          className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
          placeholder="Npr. Ulica 123, Zagreb"
          required
        />
      </label>

      <label htmlFor="email" className="grid gap-1 text-sm font-medium text-gray-700">
        Email
        <input
          type="email"
          name="email"
          id="email"
          value={formData.email}
          onChange={handleTextChange}
          className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
          placeholder="ana.horvat@example.com"
        />
      </label>

      <label htmlFor="phoneNumber" className="grid gap-1 text-sm font-medium text-gray-700">
        Phone
        <input
          type="text"
          name="phoneNumber"
          id="phoneNumber"
          value={formData.phoneNumber}
          onChange={handleTextChange}
          className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
          placeholder="+385 91 100 1001"
        />
      </label>

      <div className="grid gap-2">
        <span className="text-sm font-medium text-gray-700">Specializations</span>
        <div className="grid max-h-44 gap-2 overflow-y-auto rounded-xl border border-gray-200 p-3">
          {specializationOptions.map((specialization) => (
            <label key={specialization.id} className="flex items-center gap-2 text-sm text-slate-700">
              <input
                type="checkbox"
                checked={formData.specializationIds.includes(specialization.id)}
                onChange={() => handleSpecializationToggle(specialization.id)}
              />
              {specialization.name}
            </label>
          ))}
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-2">
        <label htmlFor="defaultAppointmentMinutes" className="grid gap-1 text-sm font-medium text-gray-700">
          Default duration
          <input
            type="number"
            name="defaultAppointmentMinutes"
            id="defaultAppointmentMinutes"
            value={formData.defaultAppointmentMinutes}
            onChange={handleNumberChange}
            min={5}
            max={240}
            step={5}
            className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
            required
          />
        </label>

        <label htmlFor="timeZone" className="grid gap-1 text-sm font-medium text-gray-700">
          Time zone
          <select name="timeZone" id="timeZone" value={formData.timeZone} onChange={handleSelectChange} className="select-element">
            {timeZoneOptions.map((timeZone) => (
              <option key={timeZone} value={timeZone}>
                {timeZone}
              </option>
            ))}
          </select>
        </label>
      </div>

      <div className="flex justify-end gap-2 pt-4">
        <button type="button" onClick={onCancel} className="rounded-xl border border-gray-200 px-4 py-2 text-sm text-gray-700 shadow-sm hover:bg-gray-50">
          Cancel
        </button>
        <button type="submit" className="rounded-xl bg-slate-800 px-4 py-2 text-sm text-white shadow-sm hover:bg-slate-700">
          {mode === "create" ? "Create" : "Save"}
        </button>
      </div>
      </fieldset>
    </form>
  );
}
