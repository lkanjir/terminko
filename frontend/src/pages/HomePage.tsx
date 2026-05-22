import { Link } from "react-router-dom";
import { CallInIcon, EyeIcon, MorePeopleIcon, SpecializationsIcon, TimeDecreseIcon } from "../components/icons";
import type { DashboardCardItem } from "../components/ui/DashboardCardsSection";
import DashboardCardsSection from "../components/ui/DashboardCardsSection";
import DashboardPageHeader from "../components/ui/DashboardPageHeader";
import DataTable, { type DataTableColumn } from "../components/ui/DataTable";

type Call = {
  id: number;
  phoneNumber: string;
  timestamp: string;
  duration: number;
  details: string;
};

function getDurationFormat(duration: number) {
  const minutes = Math.floor(duration / 60);
  const seconds = duration % 60;

  if (minutes === 0) {
    return `${seconds}sec`;
  }

  return `${minutes}min ${seconds}sec`;
}

function formatTimestamp(timestamp: string) {
  const date = new Date(timestamp);
  const today = new Date();

  const isToday = date.getDate() === today.getDate() && date.getMonth() === today.getMonth() && date.getFullYear() === today.getFullYear();

  const time = date.toLocaleTimeString("hr-HR", {
    hour: "2-digit",
    minute: "2-digit",
  });

  if (isToday) {
    return `Today, ${time}`;
  }

  return `${date.toLocaleDateString("hr-HR")}, ${time}`;
}

const cardData: DashboardCardItem[] = [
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

const callColumns: DataTableColumn<Call>[] = [
  {
    id: "phoneNumber",
    header: "Phone number",
    widthClassName: "w-[16%]",
    cellClassName: "font-semibold",
    render: (call) => call.phoneNumber,
  },
  {
    id: "timestamp",
    header: "Timestamp",
    widthClassName: "w-[16%]",
    cellClassName: "text-gray-700 break-words",
    render: (call) => formatTimestamp(call.timestamp),
  },
  {
    id: "duration",
    header: "Duration",
    widthClassName: "w-[16%]",
    render: (call) => getDurationFormat(call.duration),
  },
  {
    id: "details",
    header: "Details",
    widthClassName: "w-[42%]",
    render: (call) => call.details,
  },
  {
    id: "actions",
    header: "Actions",
    widthClassName: "w-[10%]",
    cellClassName: "align-middle",
    render: (call) => (
      <div className="flex justify-center">
        <Link to={`/call/${call.id}`} className="cursor-pointer rounded p-1 transition gover:bg-blue-200">
          <EyeIcon color="#1D4ED8" />
        </Link>
      </div>
    ),
  },
];

const HomePage = () => {
  return (
    <section className="grid gap-8 px-8 items-center">
      <DashboardPageHeader title="Admin Dashboard" />

      <DashboardCardsSection cards={cardData} />

      <DataTable data={initCalls} columns={callColumns} getRowKey={(call) => call.id} tableMinWidthClassName="min-w-[980px]" emptyRowHeightClassName="h-[24px]" />
    </section>
  );
};

export default HomePage;
