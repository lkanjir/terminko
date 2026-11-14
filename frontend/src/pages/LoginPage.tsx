import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "../auth/useAuth";

type LoginLocationState = {
  from?: string;
};

export default function LoginPage() {
  const auth = useAuth();
  const location = useLocation();
  const state = location.state as LoginLocationState | null;
  const redirectTo = state?.from ?? "/calendar";

  if (auth.isConfigured && auth.isAuthenticated) {
    return <Navigate to={redirectTo} replace />;
  }

  return (
    <main className="min-h-screen bg-slate-100 px-4 py-10 text-slate-900">
      <section className="mx-auto grid min-h-[calc(100vh-5rem)] max-w-md content-center">
        <div className="rounded-lg bg-white p-8 shadow-lg">
          <div className="grid gap-2">
            <h1 className="text-2xl font-semibold">Sign in</h1>
            <p className="text-sm text-slate-600">Use your Terminko account to continue.</p>
          </div>

          {!auth.isConfigured && (
            <div className="mt-6 rounded border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
              Authentication is not configured for this frontend environment.
            </div>
          )}

          <button
            type="button"
            onClick={() => void auth.login({ redirectUri: window.location.origin + redirectTo })}
            disabled={!auth.isConfigured}
            className="mt-6 w-full rounded bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:bg-slate-300"
          >
            Sign in
          </button>
        </div>
      </section>
    </main>
  );
}
