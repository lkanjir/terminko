import { createContext } from "react";
import type { AuthSnapshot } from "./keycloakClient";

export type AuthContextValue = AuthSnapshot & {
  login: (options?: { redirectUri?: string }) => Promise<void>;
  logout: () => Promise<void>;
  refresh: () => void;
};

export const AuthContext = createContext<AuthContextValue | null>(null);
