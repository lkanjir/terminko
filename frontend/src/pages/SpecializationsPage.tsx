import { useState } from "react";
import { apiErrorMessage } from "../services/apiError";
import { useAuth } from "../auth/useAuth";
import { AddIcon, CheckmarkIcon, DoctorsIcon, ModifyIcon, SpecializationsIcon, TrashIcon } from "../components/icons";
import Modal from "../components/ui/Modal";
import SpecializationForm, { type SpecializationFormData } from "../components/ui/SpecializationsForms";
import DashboardPageHeader from "../components/ui/DashboardPageHeader";
import type { DashboardCardItem } from "../components/ui/DashboardCardsSection";
import DashboardCardsSection from "../components/ui/DashboardCardsSection";
import DataTable, { type DataTableColumn } from "../components/ui/DataTable";
import { useDoctors } from "../hooks/useDoctors";
import { useCreateSpecialization, useDeleteSpecialization, useSpecializations, useUpdateSpecialization } from "../hooks/useSpecializations";
import type { Specialization } from "../types/specialization";
import Loader from "../components/ui/Loader";
import CouldntLoad from "../components/ui/CouldntLoad";

const SpecializationsPage = () => {
  const { isAdmin } = useAuth();
  const specializationsQuery = useSpecializations();
  const doctorsQuery = useDoctors();
  const createSpecialization = useCreateSpecialization();
  const updateSpecialization = useUpdateSpecialization();
  const deleteSpecialization = useDeleteSpecialization();

  const specializations = specializationsQuery.data ?? [];
  const doctors = doctorsQuery.data ?? [];
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const [modalMode, setModalMode] = useState<"create" | "edit">("create");
  const [selectedSpecialization, setSelectedSpecialization] = useState<Specialization | null>(null);

  const doctorCountBySpecialization = new Map<number, number>();
  doctors.forEach((doctor) => {
    doctor.specializations.forEach((specialization) => {
      doctorCountBySpecialization.set(specialization.id, (doctorCountBySpecialization.get(specialization.id) ?? 0) + 1);
    });
  });

  const activeSpecializationCount = specializations.filter((specialization) => (doctorCountBySpecialization.get(specialization.id) ?? 0) > 0).length;

  const cardData: DashboardCardItem[] = [
    { title: "Total Specializations", value: specializations.length, icon: <SpecializationsIcon color="#787776" />, colorBg: "#f6f6f6ff" },
    { title: "With Doctors", value: activeSpecializationCount, icon: <CheckmarkIcon color="#22C55E" />, colorBg: "#F0FDF4" },
    { title: "Total Doctors", value: doctors.length, icon: <DoctorsIcon color="#1D4ED8" />, colorBg: "#F5FBFF" },
  ];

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

  async function handleCreate(formData: SpecializationFormData) {
    await createSpecialization.mutateAsync({
      name: formData.name,
      description: formData.description,
    });
    closeModal();
  }

  async function handleUpdate(formData: SpecializationFormData) {
    if (!selectedSpecialization) {
      return;
    }

    await updateSpecialization.mutateAsync({
      id: selectedSpecialization.id,
      payload: {
        name: formData.name,
        description: formData.description,
      },
    });
    closeModal();
  }

  async function handleDelete(id: number) {
    const shouldDelete = window.confirm("Delete this specialization?");

    if (!shouldDelete) {
      return;
    }

    setDeleteError(null);
    try { await deleteSpecialization.mutateAsync(id); }
    catch (error) { setDeleteError(apiErrorMessage(error, "Could not delete the specialization.")); }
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
      header: "Doctors",
      widthClassName: "w-[16%]",
      cellClassName: "font-semibold",
      render: (specialization) => doctorCountBySpecialization.get(specialization.id) ?? 0,
    },
    {
      id: "description",
      header: "Description",
      cellClassName: "text-gray-700",
      render: (specialization) => specialization.description || "No description",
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
          <button type="button" className="cursor-pointer rounded p-1 transition hover:bg-red-200" onClick={() => void handleDelete(specialization.id)}>
            <TrashIcon />
          </button>
        </div>
      ),
    },
  ];

  if (specializationsQuery.isLoading) {
    return (
      <div className="grid items-center h-full">
        <Loader text="Loading specializations..." />
      </div>
    );
  }

  if (specializationsQuery.isError) {
    return <CouldntLoad text="specialization data" />;
  }

  return (
    <section className="grid gap-8 px-8 items-center">
      <DashboardPageHeader
        title="Specializations"
        description="Manage the medical specialties available in the system. Define new departments and assign professional staff."
        action={isAdmin && (
          <button className="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded flex items-center gap-2 cursor-pointer sm:w-auto whitespace-nowrap" onClick={openCreateModal}>
            <AddIcon color="#ffffff" /> Add Specialization
          </button>
        )}
      />

      <DashboardCardsSection cards={cardData} />

      {deleteError && <p role="alert" className="rounded border border-red-200 bg-red-50 p-3 text-sm text-red-700">{deleteError}</p>}
      <DataTable data={specializations} columns={isAdmin ? specializationColumns : specializationColumns.filter((column) => column.id !== "actions")} getRowKey={(specialization) => specialization.id} />

      <Modal isOpen={isAdmin && isModalOpen} onClose={closeModal} title={modalMode === "create" ? "Add Specialization" : "Edit Specialization"}>
        <SpecializationForm
          mode={modalMode}
          initialData={selectedSpecialization}
          onSubmit={modalMode === "create" ? handleCreate : handleUpdate}
          onCancel={closeModal}
        />
      </Modal>
    </section>
  );
};

export default SpecializationsPage;
