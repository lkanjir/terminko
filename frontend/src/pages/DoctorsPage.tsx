import { useState } from "react";
import { apiErrorMessage } from "../services/apiError";
import { isAxiosError } from "axios";
import { Link } from "react-router-dom";
import { useAuth } from "../auth/useAuth";
import { AddIcon, DoctorsIcon, ModifyIcon, MorePeopleIcon, SunshadeIcon, TrashIcon } from "../components/icons";
import Modal from "../components/ui/Modal";
import DoctorsForm, { type DoctorsFormData } from "../components/ui/DoctorsForms";
import DashboardPageHeader from "../components/ui/DashboardPageHeader";
import type { DashboardCardItem } from "../components/ui/DashboardCardsSection";
import DashboardCardsSection from "../components/ui/DashboardCardsSection";
import DataTable, { type DataTableColumn } from "../components/ui/DataTable";
import { useCreateDoctor, useDeleteDoctor, useDoctors, useUpdateDoctor, useUpdateDoctorActive } from "../hooks/useDoctors";
import { useSpecializations } from "../hooks/useSpecializations";
import type { Doctor } from "../types/doctor";
import Loader from "../components/ui/Loader";
import CouldntLoad from "../components/ui/CouldntLoad";
import InfoLabel from "../components/ui/InfoLabel";

const DoctorsPage = () => {
  const { isAdmin } = useAuth();
  const doctorsQuery = useDoctors();
  const specializationsQuery = useSpecializations();
  const createDoctor = useCreateDoctor();
  const updateDoctor = useUpdateDoctor();
  const deleteDoctor = useDeleteDoctor();
  const updateDoctorActive = useUpdateDoctorActive();

  const doctors = doctorsQuery.data ?? [];
  const specializations = specializationsQuery.data ?? [];
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const [modalMode, setModalMode] = useState<"create" | "edit">("create");
  const [selectedDoctor, setSelectedDoctor] = useState<Doctor | null>(null);
  const [activationError, setActivationError] = useState<{ doctor: Doctor; message: string; reviewBookings: boolean } | null>(null);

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

    setDeleteError(null);
    try { await deleteDoctor.mutateAsync(id); }
    catch (error) { setDeleteError(apiErrorMessage(error, "Could not delete the doctor.")); }
  }

  async function handleToggleActive(doctor: Doctor) {
    if (!isAdmin || updateDoctorActive.isPending) {
      return;
    }

    const active = !doctor.isActive;
    if (!active && !window.confirm(`Deactivate ${doctor.fullName} and block new bookings?`)) {
      return;
    }
    setActivationError(null);

    try {
      await updateDoctorActive.mutateAsync({ id: doctor.id, active });
    } catch (error) {
      const response = isAxiosError<{ message?: string }>(error) ? error.response : undefined;
      setActivationError({
        doctor,
        message: response?.data?.message ?? "Could not change the doctor's status.",
        reviewBookings: !active && response?.status === 400,
      });
    }
  }

  const doctorColumns: DataTableColumn<Doctor>[] = [
    {
      id: "fullName",
      header: "Full name",
      widthClassName: "w-[16%]",
      cellClassName: "font-semibold",
      render: (doctor) => (
        <div className="grid justify-items-start gap-1">
          <span>{doctor.fullName}</span>
          <InfoLabel label={doctor.isActive ? "Active" : "Inactive"} tone={doctor.isActive ? "success" : "neutral"} />
        </div>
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
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => void handleToggleActive(doctor)}
            disabled={updateDoctorActive.isPending}
            aria-label={`${doctor.isActive ? "Deactivate" : "Activate"} ${doctor.fullName}`}
            className="rounded border border-slate-300 px-2 py-1 text-sm hover:bg-slate-100 disabled:opacity-50"
          >
            {doctor.isActive ? "Deactivate" : "Activate"}
          </button>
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

      {isAdmin && activationError && (
        <div className="grid justify-items-start gap-2 rounded border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">
          <p role="alert"><strong>{activationError.doctor.fullName}</strong> — {activationError.message}</p>
          {activationError.reviewBookings && (
            <Link className="font-semibold underline" to={`/calendar?doctorId=${activationError.doctor.id}&reviewBookings=true`}>
              Review appointments before deactivating
            </Link>
          )}
        </div>
      )}

      {deleteError && <p role="alert" className="rounded border border-red-200 bg-red-50 p-3 text-sm text-red-700">{deleteError}</p>}
      <DataTable data={doctors} columns={isAdmin ? doctorColumns : doctorColumns.filter((column) => column.id !== "actions")} getRowKey={(doctor) => doctor.id} tableMinWidthClassName="min-w-[1120px]" />

      <Modal isOpen={isAdmin && isModalOpen} onClose={closeModal} title={modalMode === "create" ? "Add Doctor" : "Edit Doctor"}>
        <DoctorsForm
          mode={modalMode}
          initialData={selectedDoctor}
          specializationOptions={specializations}
          onSubmit={modalMode === "create" ? handleCreate : handleUpdate}
          onCancel={closeModal}
        />
      </Modal>
    </section>
  );
};

export default DoctorsPage;
