import { useState } from "react";
import { Link } from "react-router-dom";
import { CallInIcon, EyeIcon, MorePeopleIcon, SpecializationsIcon, TimeDecreseIcon } from "../components/icons";
import type { DashboardCardItem } from "../components/ui/DashboardCardsSection";
import DashboardCardsSection from "../components/ui/DashboardCardsSection";
import DashboardPageHeader from "../components/ui/DashboardPageHeader";
import DataTable, { type DataTableColumn } from "../components/ui/DataTable";
import { useDoctorCount } from "../hooks/useDoctors";
import { useSpecializationCount } from "../hooks/useSpecializations";
import { useAverageCallDuration, useCallCount, useCalls } from "../hooks/calls/useCalls";
import type { Call } from "../types/calls/call";
import Loader from "../components/ui/Loader";
import CouldntLoad from "../components/ui/CouldntLoad";
import InfoLabel from "../components/ui/InfoLabel";
import { callStatuses } from "../features/calls/callStatus";

function getDurationFormat(duration: number | null | undefined, inProgress = false) {
  if (duration == null) {
    return inProgress ? "In progress" : "Not available";
  }

  const minutes = Math.floor(duration / 60);
  const seconds = duration % 60;

  if (minutes === 0) {
    return `${seconds}sec`;
  }

  return `${minutes}min ${seconds}sec`;
}

function formatTimestamp(timestamp: string | null | undefined) {
  if (!timestamp) {
    return "Not started";
  }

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

const callColumns: DataTableColumn<Call>[] = [
  {
    id: "phoneNumber",
    header: "Phone number",
    widthClassName: "w-[16%]",
    cellClassName: "font-semibold",
    render: (call) => call.callerPhone || "Unknown",
  },
  {
    id: "timestamp",
    header: "Timestamp",
    widthClassName: "w-[16%]",
    cellClassName: "text-gray-700 break-words",
    render: (call) => formatTimestamp(call.startedAt ?? call.createdAt),
  },
  {
    id: "duration",
    header: "Duration",
    widthClassName: "w-[16%]",
    render: (call) => getDurationFormat(call.durationSeconds, call.status === "IN_PROGRESS"),
  },
  {
    id: "details",
    header: "Details",
    widthClassName: "w-[42%]",
    render: (call) => (
      <div className="flex flex-wrap items-center gap-2">
        <InfoLabel {...callStatuses[call.status]} />
        <span>{call.outcome || call.summary}</span>
      </div>
    ),
  },
  {
    id: "actions",
    header: "Actions",
    widthClassName: "w-[10%]",
    cellClassName: "align-middle",
    render: (call) => (
      <div className="flex justify-center">
        <Link to={`/call/${call.id}`} className="cursor-pointer rounded p-1 transition hover:bg-blue-200">
          <EyeIcon color="#1D4ED8" />
        </Link>
      </div>
    ),
  },
];

const HomePage = () => {
  const [page, setPage] = useState(0);
  const callsQuery = useCalls(page);
  const doctorCountQuery = useDoctorCount();
  const specializationCountQuery = useSpecializationCount();
  const callCountQuery = useCallCount();
  const averageDurationQuery = useAverageCallDuration();

  const calls = callsQuery.data?.content ?? [];
  const averageDuration = Math.round(averageDurationQuery.data ?? 0);

  const cardData: DashboardCardItem[] = [
    { title: "Total Doctors", value: doctorCountQuery.data ?? 0, icon: <MorePeopleIcon color="#1D4ED8" />, colorBg: "#F5FBFF" },
    { title: "Specializations", value: specializationCountQuery.data ?? 0, icon: <SpecializationsIcon color="#22C55E" />, colorBg: "#F0FDF4" },
    { title: "Total calls", value: callCountQuery.data ?? 0, icon: <CallInIcon color="#9128e1" />, colorBg: "#e7dfed" },
    { title: "Average duration", value: getDurationFormat(averageDuration), icon: <TimeDecreseIcon color="#f54900" />, colorBg: "#ffedd4" },
  ];

  if (callsQuery.isLoading) {
    return (
      <div className="grid items-center h-full">
        <Loader text="Loading main dashboard..." />
      </div>
    );
  }

  if (callsQuery.isError) {
    return <CouldntLoad text="main dashboard" />;
  }

  return (
    <section className="grid gap-8 px-8 items-center">
      <DashboardPageHeader title="Admin Dashboard" />

      <DashboardCardsSection cards={cardData} />

      {callsQuery.isError ? (
        <div className="grid items-center h-full">
          <p className="text-lg text-center text-red-700">Could not load recet calls.</p>
        </div>
      ) : (
        <>
          <DataTable data={calls} columns={callColumns} getRowKey={(call) => call.id} tableMinWidthClassName="min-w-[980px]" emptyRowHeightClassName="h-[24px]"
            pagination={{ page: callsQuery.data?.page ?? page, totalElements: callsQuery.data?.totalElements ?? 0, totalPages: callsQuery.data?.totalPages ?? 0, onPageChange: setPage, isFetching: callsQuery.isFetching }} />
        </>
      )}
    </section>
  );
};

export default HomePage;
