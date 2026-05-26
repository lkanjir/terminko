import { Link, useParams } from "react-router-dom";
import { useCall } from "../hooks/calls/useCalls";
import DashboardPageHeader from "../components/ui/DashboardPageHeader";
import { ArrowIcon, CallInIcon, UserIcon, WarningIcon } from "../components/icons";
import InfoLabel from "../components/ui/InfoLabel";
import InfoField from "../components/ui/InfoField";

function formatDateTime(value: string) {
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

function formatDuration(durationSeconds: number) {
  const minutes = Math.floor(durationSeconds / 60);
  const seconds = durationSeconds % 60;

  if (minutes === 0) {
    return `${seconds} sec`;
  }

  return `${minutes}m ${seconds}sec`;
}

type TranscriptMessage = {
  id: number;
  speakerLabel: string;
  occurredAt: string;
  side: "left" | "right";
  text: string;
};

const CallDetailsPage = () => {
  const { id } = useParams();
  const callId = Number(id);

  const { data: call, isLoading, isError } = useCall(callId);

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
    contactName: "Anonimni",
    phoneNumber: "+385 123 456 7890",
    dateTime: formatDateTime(call.startedAt || call.createdAt),
    duration: formatDuration(126),
    assignedDoctor: "Dr. Jane Doe",
    specialization: "Cardiology",
    statusLabel: "Completed",
    aiConfidenceLabel: "98% AI Confidence",
  };

  const transcript = {
    messages: [
      {
        id: 1,
        speakerLabel: "AI Assistant",
        occurredAt: "10:15:02 AM",
        side: "left",
        text: "Hello, thank you for calling Terminko Medical. This is your AI assistant. How can I help you today?",
      },
      {
        id: 2,
        speakerLabel: "Patient",
        occurredAt: "10:15:15 AM",
        side: "right",
        text: "Hi, I'm calling for Ivan Horvat. I need to book a Cardiology checkup because I've been having some chest pain lately.",
      },
      {
        id: 3,
        speakerLabel: "AI Assistant",
        occurredAt: "10:15:30 AM",
        side: "left",
        text: "I'm sorry to hear about the chest pain, Ivan. Let me check the schedule for Dr. Julianne Smith. Would tomorrow at 2pm work for you?",
      },
      {
        id: 4,
        speakerLabel: "Patient",
        occurredAt: "10:15:46 AM",
        side: "right",
        text: "Yes, that works perfectly. Please book it and let me know if I need to bring anything with me.",
      },
      {
        id: 5,
        speakerLabel: "AI Assistant",
        occurredAt: "10:16:02 AM",
        side: "left",
        text: "Perfect. I have reserved the appointment and you will receive a confirmation message with the visit details shortly.",
      },
    ] satisfies TranscriptMessage[],
  };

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
                  <InfoLabel label={callOverview.aiConfidenceLabel} tone="neutral" icon={<WarningIcon size={12} color="#64748b" />} />
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                <InfoField label="Date & Time" value={callOverview.dateTime} />
                <InfoField label="Duration" value={callOverview.duration} />
                <InfoField label="Assigned Doctor" value={callOverview.assignedDoctor} />
                <InfoField label="Specialization" value={callOverview.specialization} />
              </div>
            </div>
          </div>

          <div className="rounded-[28px] bg-white px-7 py-8 shadow-lg">
            <div className="grid gap-8">
              <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <h3 className="text-[2rem] font-semibold tracking-[-0.03em] text-slate-900">Call Transcript</h3>
              </div>

              <div className="grid gap-7">
                {transcript.messages.map((message) => (
                  <div key={message.id} className="grid gap-2">
                    <div
                      className={[
                        "max-w-[88%] rounded-[20px] px-5 py-4 text-[.85rem]  shadow-sm",
                        message.side === "left" ? "mr-auto bg-sky-100 text-slate-700" : "ml-auto bg-stone-50 text-slate-900",
                      ].join(" ")}
                    >
                      {message.text}
                    </div>

                    <div className={["text-xs font-semibold uppercase tracking-wide text-slate-500", message.side === "left" ? "text-left" : "text-right"].join(" ")}>
                      {message.speakerLabel} - {message.occurredAt}
                    </div>
                  </div>
                ))}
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
