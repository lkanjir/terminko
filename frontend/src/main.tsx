import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import "./index.css";
import App from "./App.tsx";
import { BrowserRouter } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { AuthProvider } from "./auth/AuthProvider";
import { initializeAuth } from "./auth/keycloakClient";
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

initializeAuth().then((initialAuth) => {
  createRoot(document.getElementById("root")!).render(
    <StrictMode>
      <AuthProvider initialAuth={initialAuth}>
        <QueryClientProvider client={queryClient}>
          <BrowserRouter>
            <App />
          </BrowserRouter>
        </QueryClientProvider>
      </AuthProvider>
    </StrictMode>,
  );
});
