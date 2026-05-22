import { useState } from "react";
import { AddIcon, DoctorsIcon, MorePeopleIcon, SunshadeIcon } from "../components/icons";
import BaseCard from "../components/ui/BaseCard";
import Modal from "../components/ui/Modal";
import DoctorsForm from "../components/ui/DoctorsForms";
import DoctorsTable from "../components/ui/DoctorsTable";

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

type DoctorFormData = {
  fullName: string;
  isActive: boolean;
  specializations: string[];
  address: string;
  email: string;
  phone: string;
  timezone: string;
};

const cardData = [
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

  function handleCreate(formData: DoctorFormData) {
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

  function handleUpdate(formData: DoctorFormData) {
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

  return (
    <section className="grid gap-8 px-8 items-center">
      <div className="page-header">
        <h1 className="text-3xl font-semibold text-slate-900">Doctors</h1>
        <div className="flex justify-between items-start gap-2">
          <p className="mt-3 text-slate-600">Manage doctors available in the system. Add new doctors, update their information, and assign them to medical specialties.</p>
          <button className="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded flex items-center gap-2 cursor-pointer sm:w-auto whitespace-nowrap" onClick={openCreateModal}>
            <AddIcon color="#ffffff" /> Add Doctors
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-4">
        {cardData.map((card, index) => (
          <BaseCard key={index} title={card.title} value={card.value} icon={card.icon} colorBg={card.colorBg} />
        ))}
      </div>

      <DoctorsTable data={doctors} onEdit={openEditModal} onDelete={handleDelete} />

      <Modal isOpen={isModalOpen} onClose={closeModal} title={modalMode === "create" ? "Add Doctor" : "Edit Doctor"}>
        <DoctorsForm mode={modalMode} initialData={selectedSpecialization} onSubmit={modalMode === "create" ? handleCreate : handleUpdate} onCancel={closeModal} />
      </Modal>
    </section>
  );
};

export default DoctorsPage;
