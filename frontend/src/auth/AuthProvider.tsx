import { useEffect, useMemo, useState, type ReactNode } from "react";
import { AuthContext, type AuthContextValue } from "./AuthContext";
import { getAuthSnapshot, login, logout, subscribeToAuthChanges, type AuthSnapshot } from "./keycloakClient";

type AuthProviderProps = {
  initialAuth: AuthSnapshot;
  children: ReactNode;
};

export function AuthProvider({ initialAuth, children }: AuthProviderProps) {
  const [auth, setAuth] = useState(initialAuth);
  useEffect(() => subscribeToAuthChanges(() => setAuth(getAuthSnapshot())), []);

  const value = useMemo<AuthContextValue>(
    () => ({
      ...auth,
      login,
      logout,
      refresh: () => setAuth(getAuthSnapshot()),
    }),
    [auth],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
