import { useState } from "react";
import { AddIcon, DoctorsIcon, ModifyIcon, MorePeopleIcon, SunshadeIcon, TrashIcon } from "../components/icons";
import Modal from "../components/ui/Modal";
import DoctorsForm, { type DoctorsFormData } from "../components/ui/DoctorsForms";
import DashboardPageHeader from "../components/ui/DashboardPageHeader";
import type { DashboardCardItem } from "../components/ui/DashboardCardsSection";
import DashboardCardsSection from "../components/ui/DashboardCardsSection";
import DataTable, { type DataTableColumn } from "../components/ui/DataTable";

type Doctor = {
  id: number;
  fullName: string;
  isActive: boolean;
  specializations: string[];
  address: string;
  email: string;
  phone: string;
  timezone: string;
};

const cardData: DashboardCardItem[] = [
  { title: "Total Doctors", value: 123, icon: <MorePeopleIcon color="#1D4ED8" />, colorBg: "#F5FBFF" },
  { title: "Currently Available", value: 24, icon: <DoctorsIcon color="#22C55E" />, colorBg: "#F0FDF4" },
  { title: "Doctors on Leave", value: 22, icon: <SunshadeIcon color="#f54900" />, colorBg: "#ffedd4" },
];

const initDoctors: Doctor[] = [
  {
    id: 1,
    fullName: "Dr. John Doe",
    isActive: true,
    specializations: ["Cardiology", "Internal Medicine"],
    address: "123 Main St, City",
    email: "john.doe@example.com",
    phone: "+123456789",
    timezone: "CET",
  },
  {
    id: 2,
    fullName: "Dr. Jane Smith",
    isActive: true,
    specializations: ["Pediatrics", "Allergy"],
    address: "456 Oak Ave, City",
    email: "jane.smith@example.com",
    phone: "+123456789",
    timezone: "CET",
  },
  {
    id: 3,
    fullName: "Dr. Pero Peric",
    isActive: false,
    specializations: ["Internal Medicine", "Allergy"],
    address: "456 Varaždinska, City",
    email: "pero.peric@example.com",
    phone: "+123456789",
    timezone: "CET",
  },
];

const DoctorsPage = () => {
  const [doctors, setDoctors] = useState<Doctor[]>(initDoctors);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [modalMode, setModalMode] = useState("create");
  const [selectedSpecialization, setSelectedSpecialization] = useState<Doctor | null>(null);

  function openCreateModal() {
    setModalMode("create");
    setSelectedSpecialization(null);
    setIsModalOpen(true);
  }

  function openEditModal(doctor: Doctor) {
    setModalMode("edit");
    setSelectedSpecialization(doctor);
    setIsModalOpen(true);
  }

  function closeModal() {
    setIsModalOpen(false);
    setSelectedSpecialization(null);
  }

  function handleCreate(formData: DoctorsFormData) {
    const newDoctor: Doctor = {
      id: doctors.length > 0 ? Math.max(...doctors.map((doctor) => doctor.id)) + 1 : 1,
      fullName: formData.fullName,
      isActive: formData.isActive,
      specializations: formData.specializations,
      address: formData.address,
      email: formData.email,
      phone: formData.phone,
      timezone: formData.timezone,
    };

    setDoctors((prev) => [...prev, newDoctor]);
    console.log("Creating doctor with data:", newDoctor);

    closeModal();
  }

  function handleUpdate(formData: DoctorsFormData) {
    if (!selectedSpecialization) {
      return;
    }

    setDoctors((prev) =>
      prev.map((doctor) =>
        doctor.id === selectedSpecialization.id
          ? {
              ...doctor,
              ...formData,
            }
          : doctor,
      ),
    );
    console.log("Updating doctor with data:", formData);

    alert("Doctor updated successfully!");

    closeModal();
  }

  function handleDelete(id: number) {
    const shouldDelete = window.confirm("Are you sure you want to delete this specialization?");

    if (!shouldDelete) {
      return;
    }

    setDoctors((prev) => prev.filter((doctor) => doctor.id !== id));
    console.log("Deleting specialization with id:", id);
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
          <span>{doctor.phone}</span>
          <span className="text-xs text-gray-500">{doctor.email}</span>
        </div>
      ),
    },
    {
      id: "specializations",
      header: "Specializations",
      widthClassName: "w-[42%]",
      render: (doctor) => (
        <div className="flex flex-wrap gap-2">
          {doctor.specializations.map((specialization, index) => (
            <span key={`${doctor.id}-${specialization}-${index}`} className="basic-label inline-flex whitespace-nowrap">
              {specialization}
            </span>
          ))}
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
          <button type="button" className="cursor-pointer rounded p-1 transition hover:bg-red-200" onClick={() => handleDelete(doctor.id)}>
            <TrashIcon />
          </button>
        </div>
      ),
    },
  ];

  return (
    <section className="grid gap-8 px-8 items-center">
      <DashboardPageHeader
        title="Doctors"
        description="Manage doctors available in the system. Add new doctors, update their information, and assign them to medical specialties."
        action={
          <button className="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded flex items-center gap-2 cursor-pointer sm:w-auto whitespace-nowrap" onClick={openCreateModal}>
            <AddIcon color="#ffffff" /> Add Doctors
          </button>
        }
      />

      <DashboardCardsSection cards={cardData} />

      <DataTable data={doctors} columns={doctorColumns} getRowKey={(doctor) => doctor.id} tableMinWidthClassName="min-w-[980px]" />

      <Modal isOpen={isModalOpen} onClose={closeModal} title={modalMode === "create" ? "Add Doctor" : "Edit Doctor"}>
        <DoctorsForm mode={modalMode} initialData={selectedSpecialization} onSubmit={modalMode === "create" ? handleCreate : handleUpdate} onCancel={closeModal} />
      </Modal>
    </section>
  );
};

export default DoctorsPage;
