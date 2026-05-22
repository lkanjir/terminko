import { CallInIcon, MorePeopleIcon, SpecializationsIcon, TimeDecreseIcon } from "../components/icons";
import BaseCard from "../components/ui/BaseCard";
import CallsTable from "../components/ui/CallsTable";

type Call = {
  id: number;
  phoneNumber: string;
  timestamp: string;
  duration: number;
  details: string;
};

const cardData = [
  { title: "Total Doctors", value: 24, icon: <MorePeopleIcon color="#1D4ED8" />, colorBg: "#F5FBFF" },
  { title: "Specializations", value: 12, icon: <SpecializationsIcon color="#22C55E" />, colorBg: "#F0FDF4" },
  { title: "Total calls", value: "3124", icon: <CallInIcon color="#9128e1" />, colorBg: "#e7dfed" },
  { title: "Average duration", value: "4m12s", icon: <TimeDecreseIcon color="#f54900" />, colorBg: "#ffedd4" },
];

const initCalls: Call[] = [
  { id: 1, phoneNumber: "+385 91 111 1111", timestamp: "2026-05-22T08:15:00", duration: 192, details: "Appointment confirmed" },
  { id: 2, phoneNumber: "+385 91 222 2222", timestamp: "2026-05-22T08:42:00", duration: 108, details: "Missed call follow-up" },
  { id: 3, phoneNumber: "+385 91 333 3333", timestamp: "2026-05-22T09:05:00", duration: 365, details: "Rescheduled consultation" },
  { id: 4, phoneNumber: "+385 91 444 4444", timestamp: "2026-05-22T09:27:00", duration: 151, details: "Insurance question" },
  { id: 5, phoneNumber: "+385 91 555 5555", timestamp: "2026-05-22T10:11:00", duration: 59, details: "Voicemail left" },
  { id: 6, phoneNumber: "+385 91 666 6666", timestamp: "2026-05-22T10:36:00", duration: 284, details: "Prescription renewal" },
  { id: 7, phoneNumber: "+385 91 777 7777", timestamp: "2026-05-22T11:02:00", duration: 430, details: "New patient intake" },
  { id: 8, phoneNumber: "+385 91 888 8888", timestamp: "2026-05-22T11:48:00", duration: 82, details: "Callback requested" },
  { id: 9, phoneNumber: "+385 91 999 9999", timestamp: "2026-05-20T12:14:00", duration: 336, details: "Lab results discussion" },
];

const HomePage = () => {
  return (
    <section className="grid gap-8 px-8 items-center">
      <div className="page-header">
        <h1 className="text-3xl font-semibold text-slate-900">Admin Dashboard</h1>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        {cardData.map((card, index) => (
          <BaseCard key={index} title={card.title} value={card.value} icon={card.icon} colorBg={card.colorBg} />
        ))}
      </div>

      <CallsTable data={initCalls} />
    </section>
  );
};

export default HomePage;
