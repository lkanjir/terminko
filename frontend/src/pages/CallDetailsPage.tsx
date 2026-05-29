import { Link, useParams } from "react-router-dom";
import { useCall } from "../hooks/calls/useCalls";
import { useCallMessages } from "../hooks/calls/useCallMessages";
import DashboardPageHeader from "../components/ui/DashboardPageHeader";
import { ArrowIcon, CallInIcon, UserIcon } from "../components/icons";
import InfoLabel from "../components/ui/InfoLabel";
import InfoField from "../components/ui/InfoField";
import type { CallMessageSpeaker } from "../types/calls/callMessage";
import Loader from "../components/ui/Loader";
import CouldntLoad from "../components/ui/CouldntLoad";

function formatDateTime(value: string | null | undefined) {
  if (!value) {
    return "Not available";
  }

  const date = new Date(value);

  return date.toLocaleString("en-US", {
    month: "short",
    day: "numeric",
    year: "numeric",
    hour: "numeric",
    minute: "2-digit",
    hour12: true,
  });
}

function formatTime(value: string | null | undefined) {
  if (!value) {
    return "";
  }

  return new Date(value).toLocaleTimeString("en-US", {
    hour: "numeric",
    minute: "2-digit",
    second: "2-digit",
    hour12: true,
  });
}

function formatDuration(durationSeconds: number | null | undefined) {
  if (durationSeconds == null) {
    return "In progress";
  }

  const minutes = Math.floor(durationSeconds / 60);
  const seconds = durationSeconds % 60;

  if (minutes === 0) {
    return `${seconds} sec`;
  }

  return `${minutes}m ${seconds}sec`;
}

function speakerLabel(speaker: CallMessageSpeaker) {
  if (speaker === "CALLER") {
    return "Caller";
  }

  if (speaker === "AGENT") {
    return "AI Assistant";
  }

  return "System";
}

const CallDetailsPage = () => {
  const { id } = useParams();
  const callId = Number(id);

  const { data: call, isLoading, isError } = useCall(callId);
  const messagesQuery = useCallMessages(callId);

  if (!id || Number.isNaN(callId)) {
    return <div>Invalid call id.</div>;
  }

  if (isLoading) {
    return <div>loading...</div>;
  }

  if (isError || !call) {
    return <div>Call not found.</div>;
  }

  const callOverview = {
    contactName: call.callerPhone || "Unknown caller",
    phoneNumber: call.callerPhone || "No phone number",
    startedAt: formatDateTime(call.startedAt || call.createdAt),
    endedAt: formatDateTime(call.endedAt),
    duration: formatDuration(call.durationSeconds),
    statusLabel: call.status,
  };
  const messages = messagesQuery.data ?? [];

  if (messagesQuery.isLoading) {
    return (
      <div className="grid items-center h-full">
        <Loader text="Loading call details..." />
      </div>
    );
  }

  if (messagesQuery.isError) {
    return <CouldntLoad text="call detail data" />;
  }

  return (
    <section className="grid gap-2 px-8">
      <div className="flex justify-start items-center gap-2">
        <Link className="p-1 rounded hover:bg-slate-300 cursor-pointer" to={"/dashboard"}>
          <ArrowIcon color="#45556c" className="rotate-180" size={20} />
        </Link>
        <span className="text-slate-600">Back to dashboard</span>
      </div>
      <DashboardPageHeader title={`Call Details - #${callId}`} description="Review call information, patient communication, and more" />

      <div className="grid gap-4 xl:grid-cols-[minmax(0,1fr)_280px] xl:items-start">
        <div className="grid gap-4">
          <div className="rounded-2xl bg-white p-7 shadow-lg">
            <div className="flex flex-col gap-6">
              <div className="flex flex-col gap-4 md:flex-row md:items-start md:justify-between">
                <div className="flex items-center gap-4">
                  <div className="grid h-16 w-16 place-items-center rounded-2xl bg-slate-100 shadow-sm">
                    <UserIcon size={32} />
                  </div>

                  <div className="grid gap-1">
                    <h4 className="text-xl font-semibold text-slate-900">{callOverview.contactName}</h4>

                    <div className="flex items-center gap-2 text-slate-600">
                      <CallInIcon size={16} color="#475569" />
                      <span className="font-medium">{callOverview.phoneNumber}</span>
                    </div>
                  </div>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <InfoLabel label={callOverview.statusLabel} tone="success" />
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                <InfoField label="Started" value={callOverview.startedAt} />
                <InfoField label="Ended" value={callOverview.endedAt} />
                <InfoField label="Duration" value={callOverview.duration} />
                <InfoField label="Outcome" value={call.outcome || "No outcome yet"} />
              </div>
            </div>
          </div>

          <div className="rounded-[28px] bg-white px-7 py-8 shadow-lg">
            <div className="grid gap-8">
              <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <h3 className="text-[2rem] font-semibold tracking-[-0.03em] text-slate-900">Call Transcript</h3>
              </div>

              <div className="grid gap-7">
                {messages.length === 0 && !messagesQuery.isLoading ? <p className="text-sm text-slate-600">No transcript messages yet.</p> : null}
                {messages.map((message) => {
                  const side = message.speaker === "CALLER" ? "right" : "left";

                  return (
                    <div key={message.id} className="grid gap-2">
                      <div
                        className={["max-w-[88%] rounded-[20px] px-5 py-4 text-[.85rem] shadow-sm", side === "left" ? "mr-auto bg-sky-100 text-slate-700" : "ml-auto bg-stone-50 text-slate-900"].join(
                          " ",
                        )}
                      >
                        {message.textContent}
                      </div>

                      <div className={["text-xs font-semibold uppercase tracking-wide text-slate-500", side === "left" ? "text-left" : "text-right"].join(" ")}>
                        {speakerLabel(message.speaker)} - {formatTime(message.occurredAt)}
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>
        </div>

        <div className="self-start xl:sticky xl:top-8">
          <div className="rounded-2xl bg-white p-6 shadow-lg">
            <div className="grid gap-4">
              <h3 className="text-lg font-semibold text-slate-900">Call Metadata</h3>

              <div className="grid gap-3">
                <div className="rounded-xl bg-slate-50 px-4 py-3">
                  <span className="text-sm font-medium text-slate-500">Status</span>
                  <p className="mt-1 text-sm font-semibold text-slate-900">{call.status}</p>
                </div>

                <div className="rounded-xl bg-slate-50 px-4 py-3">
                  <span className="text-sm font-medium text-slate-500">Conversation ID</span>
                  <p className="mt-1 break-all text-sm font-semibold text-slate-900">{call.elevenLabsConversationId}</p>
                </div>

                <div className="rounded-xl bg-slate-50 px-4 py-3">
                  <span className="text-sm font-medium text-slate-500">Outcome</span>
                  <p className="mt-1 text-sm font-semibold text-slate-900">{call.outcome || "No outcome yet"}</p>
                </div>

                <div className="rounded-xl bg-slate-50 px-4 py-3">
                  <span className="text-sm font-medium text-slate-500">Summary</span>
                  <p className="mt-1 text-sm text-slate-700">{call.summary || "No summary available"}</p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};

export default CallDetailsPage;
