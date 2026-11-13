import { useState } from "react";
import { useAuth } from "../auth/useAuth";
import { AddIcon, DoctorsIcon, ModifyIcon, MorePeopleIcon, SunshadeIcon, TrashIcon } from "../components/icons";
import Modal from "../components/ui/Modal";
import DoctorsForm, { type DoctorsFormData } from "../components/ui/DoctorsForms";
import DashboardPageHeader from "../components/ui/DashboardPageHeader";
import type { DashboardCardItem } from "../components/ui/DashboardCardsSection";
import DashboardCardsSection from "../components/ui/DashboardCardsSection";
import DataTable, { type DataTableColumn } from "../components/ui/DataTable";
import { useCreateDoctor, useDeleteDoctor, useDoctors, useUpdateDoctor } from "../hooks/useDoctors";
import { useSpecializations } from "../hooks/useSpecializations";
import type { Doctor } from "../types/doctor";
import Loader from "../components/ui/Loader";
import CouldntLoad from "../components/ui/CouldntLoad";

const DoctorsPage = () => {
  const { isAdmin } = useAuth();
  const doctorsQuery = useDoctors();
  const specializationsQuery = useSpecializations();
  const createDoctor = useCreateDoctor();
  const updateDoctor = useUpdateDoctor();
  const deleteDoctor = useDeleteDoctor();

  const doctors = doctorsQuery.data ?? [];
  const specializations = specializationsQuery.data ?? [];
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [modalMode, setModalMode] = useState<"create" | "edit">("create");
  const [selectedDoctor, setSelectedDoctor] = useState<Doctor | null>(null);

  const cardData: DashboardCardItem[] = [
    { title: "Total Doctors", value: doctors.length, icon: <MorePeopleIcon color="#1D4ED8" />, colorBg: "#F5FBFF" },
    { title: "Active Doctors", value: doctors.filter((doctor) => doctor.isActive).length, icon: <DoctorsIcon color="#22C55E" />, colorBg: "#F0FDF4" },
    { title: "Inactive Doctors", value: doctors.filter((doctor) => !doctor.isActive).length, icon: <SunshadeIcon color="#f54900" />, colorBg: "#ffedd4" },
  ];

  function openCreateModal() {
    setModalMode("create");
    setSelectedDoctor(null);
    setIsModalOpen(true);
  }

  function openEditModal(doctor: Doctor) {
    setModalMode("edit");
    setSelectedDoctor(doctor);
    setIsModalOpen(true);
  }

  function closeModal() {
    setIsModalOpen(false);
    setSelectedDoctor(null);
  }

  async function handleCreate(formData: DoctorsFormData) {
    await createDoctor.mutateAsync(formData);
    closeModal();
  }

  async function handleUpdate(formData: DoctorsFormData) {
    if (!selectedDoctor) {
      return;
    }

    await updateDoctor.mutateAsync({ id: selectedDoctor.id, payload: formData });
    closeModal();
  }

  async function handleDelete(id: number) {
    const shouldDelete = window.confirm("Delete this doctor?");

    if (!shouldDelete) {
      return;
    }

    await deleteDoctor.mutateAsync(id);
  }

  const doctorColumns: DataTableColumn<Doctor>[] = [
    {
      id: "fullName",
      header: "Full name",
      widthClassName: "w-[16%]",
      cellClassName: "font-semibold",
      render: (doctor) => (
        <>
          <div className={["mt-2 mr-2 float-left h-2 w-2 rounded-full", doctor.isActive ? "bg-green-500" : "bg-red-500"].join(" ")}></div>
          {doctor.fullName}
        </>
      ),
    },
    {
      id: "address",
      header: "Address",
      widthClassName: "w-[16%]",
      cellClassName: "text-gray-700 break-words",
      render: (doctor) => doctor.address,
    },
    {
      id: "contact",
      header: "Contact",
      widthClassName: "w-[16%]",
      render: (doctor) => (
        <div className="grid items-center break-words">
          <span>{doctor.phoneNumber || "No phone"}</span>
          <span className="text-xs text-gray-500">{doctor.email || "No email"}</span>
        </div>
      ),
    },
    {
      id: "specializations",
      header: "Specializations",
      widthClassName: "w-[32%]",
      render: (doctor) => (
        <div className="flex flex-wrap gap-2">
          {doctor.specializations.map((specialization) => (
            <span key={specialization.id} className="basic-label inline-flex whitespace-nowrap">
              {specialization.name}
            </span>
          ))}
        </div>
      ),
    },
    {
      id: "defaults",
      header: "Defaults",
      widthClassName: "w-[10%]",
      render: (doctor) => (
        <div className="grid gap-1 text-xs text-slate-600">
          <span>{doctor.defaultAppointmentMinutes} min</span>
          <span>{doctor.timeZone}</span>
        </div>
      ),
    },
    {
      id: "actions",
      header: "Actions",
      widthClassName: "w-[10%]",
      render: (doctor) => (
        <div className="flex justify-start gap-2">
          <button type="button" className="cursor-pointer rounded p-1 transition hover:bg-blue-200" onClick={() => openEditModal(doctor)}>
            <ModifyIcon />
          </button>
          <button type="button" className="cursor-pointer rounded p-1 transition hover:bg-red-200" onClick={() => void handleDelete(doctor.id)}>
            <TrashIcon />
          </button>
        </div>
      ),
    },
  ];

  if (doctorsQuery.isLoading) {
    return (
      <div className="grid items-center h-full">
        <Loader text="Loading doctor data..." />
      </div>
    );
  }

  if (doctorsQuery.isError) {
    return <CouldntLoad text="doctor data" />;
  }

  return (
    <section className="grid gap-8 px-8 items-center">
      <DashboardPageHeader
        title="Doctors"
        description="Manage doctors available in the system. Add new doctors, update their information, and assign them to medical specialties."
        action={isAdmin && (
          <button className="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded flex items-center gap-2 cursor-pointer sm:w-auto whitespace-nowrap" onClick={openCreateModal}>
            <AddIcon color="#ffffff" /> Add Doctor
          </button>
        )}
      />

      <DashboardCardsSection cards={cardData} />

      <DataTable data={doctors} columns={isAdmin ? doctorColumns : doctorColumns.filter((column) => column.id !== "actions")} getRowKey={(doctor) => doctor.id} tableMinWidthClassName="min-w-[1120px]" />

      <Modal isOpen={isAdmin && isModalOpen} onClose={closeModal} title={modalMode === "create" ? "Add Doctor" : "Edit Doctor"}>
        <DoctorsForm
          mode={modalMode}
          initialData={selectedDoctor}
          specializationOptions={specializations}
          onSubmit={modalMode === "create" ? (data) => void handleCreate(data) : (data) => void handleUpdate(data)}
          onCancel={closeModal}
        />
      </Modal>
    </section>
  );
};

export default DoctorsPage;
