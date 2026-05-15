import { AddIcon, CheckmarkIcon, DoctorsIcon, SpecializationsIcon } from "../components/icons";
import BaseCard from "../components/ui/BaseCard";
import SpecializationsTable from "../components/ui/SpecializationsTable";

const cardData = [
  { title: "Total Specializations", value: 24, icon: <SpecializationsIcon />, colorPrimary: "#787776", colorBg: "#f6f6f6ff" },
  { title: "Active Specializations", value: 22, icon: <CheckmarkIcon />, colorPrimary: "#22C55E", colorBg: "#F0FDF4" },
  { title: "Total Doctors", value: 123, icon: <DoctorsIcon />, colorPrimary: "#1D4ED8", colorBg: "#F5FBFF" },
];

const specializations = [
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
  return (
    <section className="grid gap-8 p-8">
      <div className="page-header">
        <h1 className="text-3xl font-semibold text-slate-900">Specializations</h1>
        <div className="flex justify-between align-center">
          <p className="mt-3 text-slate-600">Manage the medical specialties available in the system. Define new departments and assign professional staff.</p>
          <button className="bg-blue-500 hover:bg-blue-700 text-white font-bold py-2 px-4 rounded flex items-center gap-2 cursor-pointer">
            <AddIcon color="#ffffff" /> Add Specialization
          </button>
        </div>
      </div>

      <div className="grid grid-cols-[1fr_1fr_1fr] gap-4">
        {cardData.map((card, index) => (
          <BaseCard key={index} title={card.title} value={card.value} icon={card.icon} colorPrimary={card.colorPrimary} colorBg={card.colorBg} />
        ))}
      </div>

      <SpecializationsTable data={specializations} />
    </section>
  );
};

export default SpecializationsPage;
