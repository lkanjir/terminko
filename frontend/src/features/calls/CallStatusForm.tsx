import { useState, type FormEvent } from "react";
import type { Call, UnsuccessfulCallStatus, UpdateCallStatusPayload } from "../../types/calls/call";

type CallStatusFormProps = {
    call: Call;
    isPending: boolean;
    onSubmit: (payload: UpdateCallStatusPayload) => void;
    onCancel: () => void;
};

const inputClass = "rounded border border-slate-300 px-3 py-2";

export function CallStatusForm({ call, isPending, onSubmit, onCancel }: CallStatusFormProps) {
    const [validationError, setValidationError] = useState<string | null>(null);

    function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const data = new FormData(event.currentTarget);
        const status = data.get("status") as UnsuccessfulCallStatus;
        const localEnd = String(data.get("endedAt") ?? "");
        const endedAt = localEnd ? new Date(localEnd) : new Date();
        if (!Number.isFinite(endedAt.getTime()) || (call.startedAt && endedAt.getTime() < Date.parse(call.startedAt))) {
            setValidationError("Enter an end time at or after the call start.");
            return;
        }

        const duration = String(data.get("durationSeconds") ?? "");
        const summary = String(data.get("summary") ?? "").trim();
        const outcome = String(data.get("outcome") ?? "").trim();
        setValidationError(null);
        onSubmit({
            status,
            endedAt: endedAt.toISOString(),
            durationSeconds: duration ? Number(duration) : undefined,
            summary: summary || undefined,
            outcome: outcome || undefined,
        });
    }

    return (
        <form className="grid gap-3 border-t border-slate-200 pt-5 text-sm text-slate-700" onSubmit={handleSubmit}>
            <h3 className="text-base font-semibold text-slate-900">Close call</h3>
            <fieldset disabled={isPending} className="grid gap-4 sm:grid-cols-2">
                <label className="grid gap-1">
                    Status
                    <select name="status" className={inputClass} required defaultValue="FAILED">
                        <option value="FAILED">Failed</option>
                        <option value="MISSED">Missed</option>
                    </select>
                </label>
                <label className="grid gap-1">
                    End time (local)
                    <input type="datetime-local" name="endedAt" step={1} className={inputClass} aria-describedby="call-end-hint" />
                    <span id="call-end-hint" className="text-xs text-slate-600">Uses the current time if left blank.</span>
                </label>
                <label className="grid gap-1">
                    Duration in seconds (optional)
                    <input type="number" name="durationSeconds" min={0} max={2147483647} step={1} className={inputClass} />
                </label>
                <label className="grid gap-1">
                    Outcome (optional)
                    <input name="outcome" maxLength={255} className={inputClass} />
                </label>
                <label className="grid gap-1 sm:col-span-2">
                    Summary (optional)
                    <textarea name="summary" maxLength={10000} rows={3} className={inputClass} />
                </label>
            </fieldset>
            {validationError && <p role="alert" className="text-red-700">{validationError}</p>}
            <div className="flex flex-wrap gap-2">
                <button type="submit" disabled={isPending} className="rounded bg-blue-600 px-4 py-2 font-semibold text-white hover:bg-blue-700 disabled:bg-slate-400">
                    {isPending ? "Saving…" : "Save final status"}
                </button>
                <button type="button" onClick={onCancel} disabled={isPending} className="rounded border border-slate-300 px-4 py-2 hover:bg-slate-50">
                    Cancel
                </button>
            </div>
        </form>
    );
}
