import Keycloak, { type KeycloakTokenParsed } from "keycloak-js";

export type AuthSnapshot = {
  isConfigured: boolean;
  isAuthenticated: boolean;
  token: string | null;
  userName: string | null;
  isAdmin: boolean;
  isAgent: boolean;
};

export type LoginOptions = {
  redirectUri?: string;
};

const keycloakConfig = {
  url: import.meta.env.VITE_KEYCLOAK_URL as string | undefined,
  realm: import.meta.env.VITE_KEYCLOAK_REALM as string | undefined,
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID as string | undefined,
};
const apiAudience = import.meta.env.VITE_KEYCLOAK_AUDIENCE as string | undefined;

let keycloak: Keycloak | null = null;
const authListeners = new Set<() => void>();

export function isAuthConfigured() {
  return Boolean(keycloakConfig.url && keycloakConfig.realm && keycloakConfig.clientId);
}

function userNameFromToken(tokenParsed: KeycloakTokenParsed | undefined) {
  if (!tokenParsed) {
    return null;
  }

  return (
    getStringClaim(tokenParsed, "preferred_username") ??
    getStringClaim(tokenParsed, "name") ??
    getStringClaim(tokenParsed, "email") ??
    null
  );
}

function getStringClaim(tokenParsed: KeycloakTokenParsed, key: string) {
  const value = tokenParsed[key];
  return typeof value === "string" && value.trim() !== "" ? value : null;
}

export function getAuthSnapshot(): AuthSnapshot {
  if (!isAuthConfigured()) {
    return {
      isConfigured: false,
      isAuthenticated: import.meta.env.DEV,
      token: null,
      userName: import.meta.env.DEV ? "local user" : null,
      isAdmin: false,
      isAgent: false,
    };
  }

  return {
    isConfigured: true,
    isAuthenticated: keycloak?.authenticated === true,
    token: keycloak?.token ?? null,
    userName: userNameFromToken(keycloak?.tokenParsed),
    isAdmin: keycloak?.authenticated === true && hasRole(keycloak.tokenParsed, "admin"),
    isAgent: keycloak?.authenticated === true && hasRole(keycloak.tokenParsed, "agent"),
  };
}

function hasRole(token: KeycloakTokenParsed | undefined, requestedRole: "admin" | "agent") {
  const realmRoles = token?.realm_access?.roles;
  const apiRoles = apiAudience ? token?.resource_access?.[apiAudience]?.roles : undefined;

  return [realmRoles, apiRoles].some((roles) => Array.isArray(roles) && roles.some(
    (role) => typeof role === "string" && role.toLowerCase() === requestedRole,
  ));
}

export function subscribeToAuthChanges(listener: () => void) {
  authListeners.add(listener);
  return () => { authListeners.delete(listener); };
}

function notifyAuthChange() {
  authListeners.forEach((listener) => listener());
}

export async function initializeAuth(): Promise<AuthSnapshot> {
  if (!isAuthConfigured()) {
    return getAuthSnapshot();
  }

  keycloak = new Keycloak({
    url: keycloakConfig.url!,
    realm: keycloakConfig.realm!,
    clientId: keycloakConfig.clientId!,
  });
  keycloak.onAuthRefreshSuccess = notifyAuthChange;
  keycloak.onAuthLogout = notifyAuthChange;

  await keycloak.init({
    onLoad: "check-sso",
    pkceMethod: "S256",
    checkLoginIframe: false,
    silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
  });

  return getAuthSnapshot();
}

export async function login(options: LoginOptions = {}) {
  if (!keycloak) {
    return;
  }


  await keycloak.login({
    redirectUri: options.redirectUri ?? window.location.origin,
  });
}

export async function logout() {
  if (!keycloak) {
    return;
  }

  await keycloak.logout({
    redirectUri: window.location.origin,
  });
}

export async function getAccessToken(rejectedToken?: string) {
  if (!keycloak || keycloak.authenticated !== true) {
    return null;
  }

  if (rejectedToken && keycloak.token !== rejectedToken) {
    return keycloak.token ?? null;
  }

  try {
    await keycloak.updateToken(rejectedToken ? -1 : 30);
    return keycloak.token ?? null;
  } catch (error) {
    keycloak.clearToken();
    throw error;
  }
}

export function invalidateAuthSession(rejectedToken: string) {
  if (keycloak?.token === rejectedToken) {
    keycloak.clearToken();
  }
}
