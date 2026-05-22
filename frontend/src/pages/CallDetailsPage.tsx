import { useParams } from "react-router-dom";
import { useCall } from "../hooks/calls/useCalls";

const CallDetailsPage = () => {
  const { id } = useParams();
  const callId = Number(id);

  const { data: call, isLoading, isError } = useCall(callId);

  if (!id || Number.isNaN(callId)) {
    return <div>Invalid call id.</div>;
  }

  if (isLoading) {
    <div>loading...</div>;
  }

  if (isError || !call) {
    return <div>Call not found.</div>;
  }

  return (
    <section className="grid gap-6 px-8">
      <h1 className="text-3xl font-semibold">Call #{callId}</h1>
      <h1 className="text-3xl font-semibold">Call </h1>
    </section>
  );
};

export default CallDetailsPage;
