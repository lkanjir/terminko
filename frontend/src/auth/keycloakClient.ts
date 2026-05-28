import Keycloak, { type KeycloakTokenParsed } from "keycloak-js";

export type AuthSnapshot = {
  isConfigured: boolean;
  isAuthenticated: boolean;
  token: string | null;
  userName: string | null;
};

const keycloakConfig = {
  url: import.meta.env.VITE_KEYCLOAK_URL as string | undefined,
  realm: import.meta.env.VITE_KEYCLOAK_REALM as string | undefined,
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID as string | undefined,
};

let keycloak: Keycloak | null = null;

function isConfigured() {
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
  if (!isConfigured()) {
    return {
      isConfigured: false,
      isAuthenticated: true,
      token: null,
      userName: "local user",
    };
  }

  return {
    isConfigured: true,
    isAuthenticated: keycloak?.authenticated === true,
    token: keycloak?.token ?? null,
    userName: userNameFromToken(keycloak?.tokenParsed),
  };
}

export async function initializeAuth(): Promise<AuthSnapshot> {
  if (!isConfigured()) {
    return getAuthSnapshot();
  }

  keycloak = new Keycloak({
    url: keycloakConfig.url!,
    realm: keycloakConfig.realm!,
    clientId: keycloakConfig.clientId!,
  });

  await keycloak.init({
    onLoad: "check-sso",
    pkceMethod: "S256",
    silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
  });

  return getAuthSnapshot();
}

export async function login() {
  if (!keycloak) {
    return;
  }

  await keycloak.login({
    redirectUri: window.location.origin,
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

export async function getAccessToken() {
  if (!keycloak || keycloak.authenticated !== true) {
    return null;
  }

  await keycloak.updateToken(30);
  return keycloak.token ?? null;
}
