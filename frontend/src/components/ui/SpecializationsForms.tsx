import { useState } from "react";
import { apiErrorMessage } from "../../services/apiError";

export type SpecializationFormData = {
  name: string;
  description: string;
  totalDoctors: number;
};

type SpecializationFormProps = {
  mode: string;
  initialData?: (Partial<SpecializationFormData> & { doctorsCount?: number }) | null;
  onSubmit: (data: SpecializationFormData) => Promise<void>;
  onCancel: () => void;
};

function initialFormData(initialData?: (Partial<SpecializationFormData> & { doctorsCount?: number }) | null): SpecializationFormData {
  return {
    name: initialData?.name || "",
    description: initialData?.description || "",
    totalDoctors: initialData?.totalDoctors ?? initialData?.doctorsCount ?? 0,
  };
}

export default function SpecializationForm({ mode, initialData, onSubmit, onCancel }: SpecializationFormProps) {
  const [formData, setFormData] = useState<SpecializationFormData>(() => initialFormData(initialData));
  const [pending, setPending] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  function handleChange(e: React.ChangeEvent<HTMLInputElement>) {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (pending) return;
    setPending(true);
    setErrorMessage(null);
    try { await onSubmit(formData); }
    catch (error) { setErrorMessage(apiErrorMessage(error, "Could not save the specialization.")); }
    finally { setPending(false); }
  }

  return (
    <form className="space-y-4" onSubmit={(event) => void handleSubmit(event)}>
      {errorMessage && <p role="alert" className="text-sm text-red-700">{errorMessage}</p>}
      <fieldset disabled={pending} className="space-y-4">
      <div>
        <label htmlFor="specializationName" className="mb-1 block text-sm font-medium text-gray-700">
          Specialization
        </label>
        <input
          type="text"
          name="name"
          id="specializationName"
          value={formData.name}
          onChange={handleChange}
          className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
          placeholder="Npr. Kardiologija"
          required
        />
      </div>

      <div>
        <label htmlFor="specializationDescription" className="mb-1 block text-sm font-medium text-gray-700">
          Description
        </label>
        <input
          type="text"
          name="description"
          id="specializationDescription"
          value={formData.description}
          onChange={handleChange}
          className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
          placeholder="Npr. Kardiologija"
          required
        />
      </div>

      {mode === "create" ? null : <span className="bg-gray-200 text-gray-700 py-1 px-2 rounded">{formData.totalDoctors} doctors</span>}

      <div className="flex justify-end gap-2 pt-4">
        <button type="button" onClick={onCancel} className="rounded-xl border border-gray-200 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50 cursor-pointer shadow-sm">
          Cancel
        </button>
        <button type="submit" className="rounded-xl bg-slate-800 px-4 py-2 text-sm text-white hover:bg-slate-700 cursor-pointer shadow-sm">
          {mode === "create" ? "Create" : "Save"}
        </button>
      </div>
      </fieldset>
    </form>
  );
}
