import { useState } from "react";
import { isAxiosError } from "axios";
import { Link, useParams } from "react-router-dom";
import { useAuth } from "../auth/useAuth";
import { useCall, useUpdateCallStatus } from "../hooks/calls/useCalls";
import { useCallMessages } from "../hooks/calls/useCallMessages";
import DashboardPageHeader from "../components/ui/DashboardPageHeader";
import { ArrowIcon, CallInIcon, UserIcon } from "../components/icons";
import InfoLabel from "../components/ui/InfoLabel";
import InfoField from "../components/ui/InfoField";
import type { CallMessageSpeaker } from "../types/calls/callMessage";
import type { Call, UpdateCallStatusPayload } from "../types/calls/call";
import Loader from "../components/ui/Loader";
import { CallStatusForm } from "../features/calls/CallStatusForm";
import { callStatuses } from "../features/calls/callStatus";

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

function formatDuration({ durationSeconds, status }: Call) {
  if (durationSeconds == null) {
    return status === "IN_PROGRESS" ? "In progress" : "Not available";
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

function CallDetails({ callId }: { callId: number }) {
  const { isAdmin, isAgent } = useAuth();
  const { data: call, isLoading } = useCall(callId);
  const messagesQuery = useCallMessages(callId);
  const updateStatus = useUpdateCallStatus(callId);
  const [showStatusForm, setShowStatusForm] = useState(false);
  const [updateError, setUpdateError] = useState<string | null>(null);

  if (isLoading) {
    return <Loader text="Loading call details..." />;
  }

  if (!call) {
    return <div>Call not found.</div>;
  }

  const canCloseCall = (isAdmin || isAgent) && call.status === "IN_PROGRESS";
  const callOverview = {
    contactName: call.callerPhone || "Unknown caller",
    phoneNumber: call.callerPhone || "No phone number",
    startedAt: formatDateTime(call.startedAt || call.createdAt),
    endedAt: formatDateTime(call.endedAt),
    duration: formatDuration(call),
  };
  const statusDisplay = callStatuses[call.status];
  const messages = messagesQuery.data ?? [];

  async function handleUpdateStatus(payload: UpdateCallStatusPayload) {
    setUpdateError(null);

    try {
      await updateStatus.mutateAsync(payload);
      setShowStatusForm(false);
    } catch (error) {
      if (isAxiosError<{ message?: string }>(error)) {
        if (error.response?.status === 409) {
          setShowStatusForm(false);
          setUpdateError("The call was updated while you were editing. Review its current status.");
          return;
        }
        setUpdateError(error.response?.data?.message ?? "Could not save the call status.");
        return;
      }
      setUpdateError("Could not save the call status.");
    }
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
                  <InfoLabel {...statusDisplay} />
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                <InfoField label="Started" value={callOverview.startedAt} />
                <InfoField label="Ended" value={callOverview.endedAt} />
                <InfoField label="Duration" value={callOverview.duration} />
                <InfoField label="Outcome" value={call.outcome || "No outcome yet"} />
              </div>

              {updateError && <p role="alert" className="rounded border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{updateError}</p>}

              {canCloseCall && (showStatusForm ? (
                <CallStatusForm
                  call={call}
                  isPending={updateStatus.isPending}
                  onSubmit={(payload) => void handleUpdateStatus(payload)}
                  onCancel={() => {
                    setUpdateError(null);
                    setShowStatusForm(false);
                  }}
                />
              ) : (
                <button type="button" onClick={() => setShowStatusForm(true)} className="self-start rounded border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50">
                  Close as failed or missed
                </button>
              ))}
            </div>
          </div>

          <div className="rounded-[28px] bg-white px-7 py-8 shadow-lg">
            <div className="grid gap-8">
              <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <h3 className="text-[2rem] font-semibold tracking-[-0.03em] text-slate-900">Call Transcript</h3>
              </div>

              <div className="grid gap-7">
                {messagesQuery.isLoading && <Loader text="Loading transcript..." />}
                {messagesQuery.isError && <p className="text-sm text-red-700">Could not load the transcript.</p>}
                {messagesQuery.isSuccess && messages.length === 0 && <p className="text-sm text-slate-600">No transcript messages yet.</p>}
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
                  <p className="mt-1 text-sm font-semibold text-slate-900">{statusDisplay.label}</p>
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
}

export default function CallDetailsPage() {
  const { id } = useParams();
  const callId = Number(id);

  if (!Number.isSafeInteger(callId) || callId < 1) {
    return <div>Invalid call id.</div>;
  }

  return <CallDetails key={callId} callId={callId} />;
}
