import { useState } from "react";
import { AddIcon, CheckmarkIcon, DoctorsIcon, ModifyIcon, SpecializationsIcon, TrashIcon } from "../components/icons";
import Modal from "../components/ui/Modal";
import SpecializationForm, { type SpecializationFormData } from "../components/ui/SpecializationsForms";
import DashboardPageHeader from "../components/ui/DashboardPageHeader";
import type { DashboardCardItem } from "../components/ui/DashboardCardsSection";
import DashboardCardsSection from "../components/ui/DashboardCardsSection";
import DataTable, { type DataTableColumn } from "../components/ui/DataTable";

type Specialization = {
  id: number;
  name: string;
  description: string;
  doctorsCount: number;
};

const cardData: DashboardCardItem[] = [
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

  const specializationColumns: DataTableColumn<Specialization>[] = [
    {
      id: "name",
      header: "Specialization",
      widthClassName: "w-[24%]",
      cellClassName: "font-semibold",
      render: (specialization) => specialization.name,
    },
    {
      id: "doctorsCount",
      header: "Number of Doctors",
      widthClassName: "w-[16%]",
      cellClassName: "font-semibold",
      render: (specialization) => specialization.doctorsCount,
    },
    {
      id: "description",
      header: "Description",
      cellClassName: "text-gray-700",
      render: (specialization) => specialization.description,
    },
    {
      id: "actions",
      header: "Actions",
      widthClassName: "w-[12%]",
      headerClassName: "text-right",
      cellClassName: "text-right",
      render: (specialization) => (
        <div className="flex justify-end gap-2">
          <button type="button" className="cursor-pointer rounded p-1 transition hover:bg-blue-200" onClick={() => openEditModal(specialization)}>
            <ModifyIcon />
          </button>
          <button type="button" className="cursor-pointer rounded p-1 transition hover:bg-red-200" onClick={() => handleDelete(specialization.id)}>
            <TrashIcon />
          </button>
        </div>
      ),
    },
  ];

  return (
    <section className="grid gap-8 px-8 items-center">
      <DashboardPageHeader
        title="Specializations"
        description="Manage the medical specialties available in the system. Define new departments and assign professional staff."
        action={
          <button className="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded flex items-center gap-2 cursor-pointer sm:w-auto whitespace-nowrap" onClick={openCreateModal}>
            <AddIcon color="#ffffff" /> Add Specialization
          </button>
        }
      />

      <DashboardCardsSection cards={cardData} />

      <DataTable data={specializations} columns={specializationColumns} getRowKey={(specialization) => specialization.id} />

      <Modal isOpen={isModalOpen} onClose={closeModal} title={modalMode === "create" ? "Add Specialization" : "Edit Specialization"}>
        <SpecializationForm mode={modalMode} initialData={selectedSpecialization} onSubmit={modalMode === "create" ? handleCreate : handleUpdate} onCancel={closeModal} />
      </Modal>
    </section>
  );
};

export default SpecializationsPage;
