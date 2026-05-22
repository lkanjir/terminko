import { useEffect, useState } from "react";
import { CloseIcon } from "../icons";

type DoctorsFormProps = {
  mode: string;
  initialData?: any;
  onSubmit: (data: any) => void;
  onCancel: () => void;
};

export type DoctorsFormData = {
  fullName: string;
  isActive: boolean;
  specializations: string[];
  address: string;
  email: string;
  phone: string;
  timezone: string;
};

const allSpecializations = ["Cardiology", "Internal Medicine", "Pediatrics", "Allergy", "Dermatology", "Neurology", "Orthopedics", "Psychiatry", "Radiology", "Surgery"];
const allTimezones = ["CET", "UTC", "EST", "PST", "MST", "GMT", "EET", "IST", "JST", "AEST"];

export default function DoctorsForm({ mode, initialData, onSubmit, onCancel }: DoctorsFormProps) {
  const [formData, setFormData] = useState<DoctorsFormData>({ fullName: "", isActive: true, specializations: [], address: "", email: "", phone: "", timezone: "" });
  const [selectedSpecialization, setSelectedSpecialization] = useState(allSpecializations[0]);
  const availableSpecializations = allSpecializations.filter((spec) => !formData.specializations.includes(spec));

  useEffect(() => {
    if (initialData) {
      setFormData({
        fullName: initialData.fullName || "",
        isActive: initialData.isActive ?? true,
        specializations: initialData.specializations || [],
        address: initialData.address || "",
        email: initialData.email || "",
        phone: initialData.phone || "",
        timezone: initialData.timezone || "CET",
      });
    } else {
      setFormData({ fullName: "", isActive: true, specializations: [], address: "", email: "", phone: "", timezone: "" });
    }
  }, [initialData]);

  useEffect(() => {
    if (availableSpecializations.length === 0) {
      setSelectedSpecialization("");
      return;
    }

    if (!availableSpecializations.includes(selectedSpecialization)) {
      setSelectedSpecialization(availableSpecializations[0]);
    }
  }, [availableSpecializations, selectedSpecialization]);

  function handleChange(e: React.ChangeEvent<HTMLInputElement>) {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  }

  function handleSelectChange(e: React.ChangeEvent<HTMLSelectElement>) {
    const { name, value } = e.target;

    if (name === "specializationSelect") {
      setSelectedSpecialization(value);
      return;
    }

    setFormData((prev) => ({ ...prev, [name]: value }));
  }

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    onSubmit(formData);
  }

  function handleAddSpecialization() {
    if (!selectedSpecialization) {
      return;
    }

    if (formData.specializations.includes(selectedSpecialization)) {
      return;
    }

    setFormData((prev) => ({
      ...prev,
      specializations: [...prev.specializations, selectedSpecialization],
    }));
  }

  function handleRemoveSpecialization(specToRemove: string) {
    setFormData((prev) => ({
      ...prev,
      specializations: prev.specializations.filter((spec) => spec !== specToRemove),
    }));
  }

  return (
    <form className="space-y-4 py-4" onSubmit={handleSubmit}>
      <div>
        <label htmlFor="fullName" className="mb-1 block text-sm font-medium text-gray-700">
          Full Name
        </label>
        <input
          type="text"
          name="fullName"
          id="fullName"
          value={formData.fullName}
          onChange={handleChange}
          className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
          placeholder="Npr. dr. Pero Peric"
          required
        />
      </div>

      <div>
        <label htmlFor="address" className="mb-1 block text-sm font-medium text-gray-700">
          Address
        </label>
        <input
          type="text"
          name="address"
          id="address"
          value={formData.address}
          onChange={handleChange}
          className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
          placeholder="Npr. Ulica123, Grad"
          required
        />
      </div>

      <div>
        <label htmlFor="email" className="mb-1 block text-sm font-medium text-gray-700">
          Email
        </label>
        <input
          type="email"
          name="email"
          id="email"
          value={formData.email}
          onChange={handleChange}
          className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
          placeholder="npr. john.doe@example.com"
          required
        />
      </div>

      <div>
        <label htmlFor="phone" className="mb-1 block text-sm font-medium text-gray-700">
          Phone
        </label>
        <input
          type="text"
          name="phone"
          id="phone"
          value={formData.phone}
          onChange={handleChange}
          className="w-full rounded-xl border border-gray-200 px-4 py-2 text-sm outline-none focus:border-slate-500"
          placeholder="Npr. 123-456-7890"
          required
        />
      </div>

      <div>
        <label htmlFor="specializations" className="mb-1 block text-sm font-medium text-gray-700">
          Specializations
        </label>
        <div className="grid">
          <div className="flex gap-2">
            <select
              name="specializationSelect"
              id="specializationSelect"
              value={selectedSpecialization}
              onChange={handleSelectChange}
              className=" select-element"
              disabled={availableSpecializations.length === 0}
            >
              {availableSpecializations.map((spec) => (
                <option key={spec} value={spec}>
                  {spec}
                </option>
              ))}
            </select>
            <span
              onClick={handleAddSpecialization}
              className={`rounded-xl px-4 py-2 text-sm text-white shadow-sm ${availableSpecializations.length === 0 ? "cursor-not-allowed bg-slate-400" : "cursor-pointer bg-slate-800 hover:bg-slate-700"}`}
            >
              Add
            </span>
          </div>
          <div className="mt-2 flex flex-wrap gap-2">
            {formData.specializations.map((spec: string, index: number) => (
              <span key={index} className="basic-label flex items-center content-center  gap-1">
                {spec}{" "}
                <div onClick={() => handleRemoveSpecialization(spec)} className="flex items-center mt-1 p-1 h-full hover:bg-gray-300 rounded cursor-pointer">
                  <CloseIcon size={12} />
                </div>
              </span>
            ))}
          </div>
        </div>
      </div>

      <div>
        <label htmlFor="timezone" className="mb-1 block text-sm font-medium text-gray-700">
          Timezone
        </label>
        <div className="flex">
          <select name="timezone" id="timezone" value={formData.timezone} onChange={handleSelectChange} className="select-element">
            {allTimezones.map((tz) => (
              <option key={tz} value={tz}>
                {tz}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className="flex justify-end gap-2 pt-4">
        <button type="button" onClick={onCancel} className="rounded-xl border border-gray-200 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50 cursor-pointer shadow-sm">
          Cancel
        </button>
        <button type="submit" className="rounded-xl bg-slate-800 px-4 py-2 text-sm text-white hover:bg-slate-700 cursor-pointer shadow-sm">
          {mode === "create" ? "Create" : "Save"}
        </button>
      </div>
    </form>
  );
}
