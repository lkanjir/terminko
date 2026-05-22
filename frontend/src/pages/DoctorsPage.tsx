import { useState } from "react";
import { AddIcon, DoctorsIcon, MorePeopleIcon, SunshadeIcon } from "../components/icons";
import BaseCard from "../components/ui/BaseCard";
import Modal from "../components/ui/Modal";
import DoctorsForm from "../components/ui/DoctorsForms";
import DoctorsTable from "../components/ui/DoctorsTable";
import { useCreateDoctor, useDeleteDoctor, useDoctors, useUpdateDoctor } from "../hooks/useDoctors";
import type { Doctor } from "../types/doctor";

type DoctorFormData = {
  fullName:string,
  specializations:number[],
  address:string,
  isActive:boolean,
  defaultAppointmentMinutes:number,
  timeZone:string,
  email:string,
  phoneNumber:string
};

const cardData = [
  { title: "Total Doctors", value: 123, icon: <MorePeopleIcon color="#1D4ED8" />, colorBg: "#F5FBFF" },
  { title: "Currently Available", value: 24, icon: <DoctorsIcon color="#22C55E" />, colorBg: "#F0FDF4" },
  { title: "Doctors on Leave", value: 22, icon: <SunshadeIcon color="#f54900" />, colorBg: "#ffedd4" },
];

const DoctorsPage = () => {
  const { data: doctors, isLoading, isError } = useDoctors();
  cardData[0].value=doctors?.content.length!;
  cardData[1].value = doctors?.content.filter((d) => d.isActive).length!;
  cardData[2].value=doctors?.content.filter((d)=>d.isActive==false).length!;
  
  const createMutation=useCreateDoctor();
  const updateMutation=useUpdateDoctor();
  const deleteMutation=useDeleteDoctor();
  
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [modalMode, setModalMode] = useState("create");
  const [selectedDoctor, setSelectedDoctor] = useState<Doctor | null>(null);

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

  function handleCreate(formData: DoctorFormData) {
    createMutation.mutate(
      {fullName: formData.fullName,
      specializationIds: formData.specializations,
      address: formData.address,
      timeZone: formData.timeZone,
      email:formData.email,
      phoneNumber:formData.phoneNumber,
      defaultAppointmentMinutes:30},
      {onSuccess:closeModal}
    )
  }

  function handleUpdate(formData: DoctorFormData) {
    if (!selectedDoctor) {
      return;
    }

    updateMutation.mutate(
      {id:selectedDoctor.id,payload:{fullName: formData.fullName,
      specializationIds: formData.specializations,
      address: formData.address,
      email:formData.email,
      phoneNumber:formData.phoneNumber,
      timeZone: formData.timeZone,
    defaultAppointmentMinutes:30}},
    {onSuccess:closeModal}
    );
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
        <h1 className="text-3xl font-semibold text-slate-900">Doctors</h1>
        <div className="flex justify-between align-center">
          <p className="mt-3 text-slate-600">Manage doctors available in the system. Add new doctors, update their information, and assign them to medical specialties.</p>
          <button className="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded flex items-center gap-2 cursor-pointer" onClick={openCreateModal}>
            <AddIcon color="#ffffff" /> Add Doctors
          </button>
        </div>
      </div>

      <div className="grid grid-cols-[1fr_1fr_1fr] gap-4">
        {cardData.map((card, index) => (
          <BaseCard key={index} title={card.title} value={card.value} icon={card.icon} colorBg={card.colorBg} />
        ))}
      </div>

      <DoctorsTable data={doctors?.content ?? []} onEdit={openEditModal} onDelete={handleDelete} />

      <Modal isOpen={isModalOpen} onClose={closeModal} title={modalMode === "create" ? "Add Doctor" : "Edit Doctor"}>
        <DoctorsForm mode={modalMode} initialData={selectedDoctor} onSubmit={modalMode === "create" ? handleCreate : handleUpdate} onCancel={closeModal} />
      </Modal>
    </section>
  );
};

export default DoctorsPage;
