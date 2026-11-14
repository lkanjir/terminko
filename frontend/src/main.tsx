import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import "./index.css";
import App from "./App.tsx";
import { BrowserRouter } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { AuthProvider } from "./auth/AuthProvider";
import { initializeAuth } from "./auth/keycloakClient";
import { AuthStartup } from "./auth/AuthStartup";
const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: (failureCount, error) => {
        const status = isAxiosError(error) ? error.response?.status : undefined;
        return status !== 401 && status !== 403 && failureCount < 3;
      },
    },
  },
});

const root = createRoot(document.getElementById("root")!);
let attempt = 0;
function start() {
  const initialization = initializeAuth();
  // Handle immediate failures before React mounts the effect that displays them.
  void initialization.catch(() => {});
  root.render(
    <StrictMode>
      <AuthStartup key={attempt++} initialization={initialization} onRetry={start}>
        {(initialAuth) => (
          <AuthProvider initialAuth={initialAuth}>
            <QueryClientProvider client={queryClient}>
              <BrowserRouter>
                <App />
              </BrowserRouter>
            </QueryClientProvider>
          </AuthProvider>
        )}
      </AuthStartup>
    </StrictMode>,
  );
}
start();
