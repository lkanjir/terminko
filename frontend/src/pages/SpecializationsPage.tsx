import { useState } from "react";
import { AddIcon, CheckmarkIcon, DoctorsIcon, SpecializationsIcon } from "../components/icons";
import BaseCard from "../components/ui/BaseCard";
import Modal from "../components/ui/Modal";
import SpecializationForm from "../components/ui/SpecializationsForms";
import SpecializationsTable from "../components/ui/SpecializationsTable";
import { useCreateSpecialization, useDeleteSpecialization, useSpecializations, useUpdateSpecialization } from "../hooks/useSpecializations";
import type { Specialization } from "../types/specialization";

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

const SpecializationsPage = () => {
  const { data: specializations, isLoading, isError } = useSpecializations();
  cardData[0].value=specializations?.content.length!;
  const createMutation=useCreateSpecialization();
  const updateMutation=useUpdateSpecialization();
  const deleteMutation=useDeleteSpecialization();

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
    createMutation.mutate(
      {name:formData.name, description:formData.description},
      {onSuccess:closeModal}
    )
  }

  function handleUpdate(formData: SpecializationFormData) {
    if (!selectedSpecialization) {
      return;
    }
    updateMutation.mutate(
      {id:selectedSpecialization.id,payload:{name:formData.name,description:formData.description}},
      {onSuccess:closeModal}
    )
  }

  function handleDelete(id: number) {
    const shouldDelete = window.confirm("Are you sure you want to delete this specialization?");

    if (!shouldDelete) {
      return;
    }
    deleteMutation.mutate(id);
  }

  if (isLoading) return <div>Učitavanje...</div>;
  if (isError) return <div>Greška.</div>;

  return (
    <section className="grid gap-8 px-8 items-center">
      <div className="page-header">
        <h1 className="text-3xl font-semibold text-slate-900">Specializations</h1>
        <div className="flex justify-between align-center">
          <p className="mt-3 text-slate-600">Manage the medical specialties available in the system. Define new departments and assign professional staff.</p>
          <button className="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded flex items-center gap-2 cursor-pointer" onClick={openCreateModal}>
            <AddIcon color="#ffffff" /> Add Specialization
          </button>
        </div>
      </div>

      <div className="grid grid-cols-[1fr_1fr_1fr] gap-4">
        {cardData.map((card, index) => (
          <BaseCard key={index} title={card.title} value={card.value} icon={card.icon} colorBg={card.colorBg} />
        ))}
      </div>

      <SpecializationsTable data={specializations?.content ?? []} onEdit={openEditModal} onDelete={handleDelete} />

      <Modal isOpen={isModalOpen} onClose={closeModal} title={modalMode === "create" ? "Add Specialization" : "Edit Specialization"}>
        <SpecializationForm mode={modalMode} initialData={selectedSpecialization} onSubmit={modalMode === "create" ? handleCreate : handleUpdate} onCancel={closeModal} />
      </Modal>
    </section>
  );
};

export default SpecializationsPage;
