import { useEffect, useState, type ReactNode } from "react";
import type { AuthSnapshot } from "./keycloakClient";

type Props = {
  initialization: Promise<AuthSnapshot>;
  onRetry: () => void;
  children: (auth: AuthSnapshot) => ReactNode;
};

export function AuthStartup({ initialization, onRetry, children }: Props) {
  const [result, setResult] = useState<{ auth: AuthSnapshot } | { failed: true } | null>(null);
  useEffect(() => {
    let active = true;
    initialization.then(
      (auth) => { if (active) setResult({ auth }); },
      () => { if (active) setResult({ failed: true }); },
    );
    return () => { active = false; };
  }, [initialization]);

  if (result && "auth" in result) return children(result.auth);
  return (
    <main className="grid min-h-screen place-content-center gap-4 bg-slate-100 p-8 text-slate-900">
      <h1 className="text-2xl font-semibold">Terminko</h1>
      {result ? <>
        <p role="alert">Could not connect to sign-in. Check your connection and try again.</p>
        <button type="button" onClick={onRetry} className="rounded bg-blue-600 px-4 py-2 text-white">Try again</button>
      </> : <p role="status">Connecting to sign-in…</p>}
    </main>
  );
}
