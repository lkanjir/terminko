import { useState } from "react";
import { AddIcon, CheckmarkIcon, DoctorsIcon, SpecializationsIcon } from "../components/icons";
import BaseCard from "../components/ui/BaseCard";
import Modal from "../components/ui/Modal";
import SpecializationForm from "../components/ui/SpecializationsForms";
import SpecializationsTable from "../components/ui/SpecializationsTable";

type Specialization = {
  id: number;
  name: string;
  description: string;
  doctorsCount: number;
};

type SpecializationFormData = {
  name: string;
  description: string;
  totalDoctors: number;
};

const cardData = [
  { title: "Total Specializations", value: 24, icon: <SpecializationsIcon color="#787776" />, colorBg: "#f6f6f6ff" },
  { title: "Active Specializations", value: 22, icon: <CheckmarkIcon color="#22C55E" />, colorBg: "#F0FDF4" },
  { title: "Total Doctors", value: 123, icon: <DoctorsIcon color="#1D4ED8" />, colorBg: "#F5FBFF" },
];

const initSpecializations = [
  {
    id: 1,
    name: "Kardiologija",
    description: "Specijalizacija za srčane bolesti...",
    doctorsCount: 12,
  },
  {
    id: 2,
    name: "Dermatologija",
    description: "Dijagnostika i liječenje bolesti kože...",
    doctorsCount: 8,
  },
  {
    id: 3,
    name: "Neurologija",
    description: "Liječenje poremećaja živčanog sustava...",
    doctorsCount: 15,
  },
  {
    id: 4,
    name: "Pedijatrija",
    description: "Zdravstvena njega novorođenčadi...",
    doctorsCount: 20,
  },
  {
    id: 5,
    name: "Kardiologija",
    description: "Specijalizacija za srčane bolesti...",
    doctorsCount: 12,
  },
  {
    id: 6,
    name: "Dermatologija",
    description: "Dijagnostika i liječenje bolesti kože...",
    doctorsCount: 8,
  },
  {
    id: 7,
    name: "Neurologija",
    description: "Liječenje poremećaja živčanog sustava...",
    doctorsCount: 15,
  },
  {
    id: 8,
    name: "Pedijatrija",
    description: "Zdravstvena njega novorođenčadi...",
    doctorsCount: 20,
  },
];

const SpecializationsPage = () => {
  const [specializations, setSpecializations] = useState<Specialization[]>(initSpecializations);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [modalMode, setModalMode] = useState("create");
  const [selectedSpecialization, setSelectedSpecialization] = useState<Specialization | null>(null);

  function openCreateModal() {
    setModalMode("create");
    setSelectedSpecialization(null);
    setIsModalOpen(true);
  }

  function openEditModal(specialization: Specialization) {
    setModalMode("edit");
    setSelectedSpecialization(specialization);
    setIsModalOpen(true);
  }

  function closeModal() {
    setIsModalOpen(false);
    setSelectedSpecialization(null);
  }

  function handleCreate(formData: SpecializationFormData) {
    const newSpecialization: Specialization = {
      id: specializations.length > 0 ? Math.max(...specializations.map((specialization) => specialization.id)) + 1 : 1,
      name: formData.name,
      description: formData.description,
      doctorsCount: formData.totalDoctors,
    };

    setSpecializations((prev) => [...prev, newSpecialization]);
    console.log("Creating specialization with data:", newSpecialization);

    closeModal();
  }

  function handleUpdate(formData: SpecializationFormData) {
    if (!selectedSpecialization) {
      return;
    }

    setSpecializations((prev) =>
      prev.map((specialization) =>
        specialization.id === selectedSpecialization.id
          ? {
              ...specialization,
              name: formData.name,
              description: formData.description,
              doctorsCount: formData.totalDoctors,
            }
          : specialization,
      ),
    );
    console.log("Updating specialization with data:", formData);

    alert("Specialization updated successfully!");

    closeModal();
  }

  function handleDelete(id: number) {
    const shouldDelete = window.confirm("Are you sure you want to delete this specialization?");

    if (!shouldDelete) {
      return;
    }

    setSpecializations((prev) => prev.filter((specialization) => specialization.id !== id));
    console.log("Deleting specialization with id:", id);
  }

  return (
    <section className="grid gap-8 px-8 items-center">
      <div className="page-header">
        <h1 className="text-3xl font-semibold text-slate-900">Specializations</h1>
        <div className="flex justify-between gap-2 items-start">
          <p className="mt-3 text-slate-600">Manage the medical specialties available in the system. Define new departments and assign professional staff.</p>
          <button className="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded flex items-center gap-2 cursor-pointer sm:w-auto whitespace-nowrap" onClick={openCreateModal}>
            <AddIcon color="#ffffff" /> Add Specialization
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-4">
        {cardData.map((card, index) => (
          <BaseCard key={index} title={card.title} value={card.value} icon={card.icon} colorBg={card.colorBg} />
        ))}
      </div>

      <SpecializationsTable data={specializations} onEdit={openEditModal} onDelete={handleDelete} />

      <Modal isOpen={isModalOpen} onClose={closeModal} title={modalMode === "create" ? "Add Specialization" : "Edit Specialization"}>
        <SpecializationForm mode={modalMode} initialData={selectedSpecialization} onSubmit={modalMode === "create" ? handleCreate : handleUpdate} onCancel={closeModal} />
      </Modal>
    </section>
  );
};

export default SpecializationsPage;
