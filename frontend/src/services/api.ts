import axios, { type InternalAxiosRequestConfig } from "axios";
import { getAccessToken, invalidateAuthSession } from "../auth/keycloakClient";

type AuthRequestConfig = InternalAxiosRequestConfig & {
    retriedAfterUnauthorized?: boolean;
};

export const forbiddenResponseEvent = "terminko:api-forbidden";

const api = axios.create({
    baseURL: "/api",
    timeout: 10000,
});

api.interceptors.request.use(async (config: AuthRequestConfig) => {
    if (!config.retriedAfterUnauthorized) {
        const token = await getAccessToken();
        if (token) {
            config.headers.set("Authorization", `Bearer ${token}`);
        }
    }

    return config;
});

api.interceptors.response.use(undefined, async (error: unknown) => {
    if (!axios.isAxiosError(error)) {
        throw error;
    }

    if (error.response?.status === 403) {
        window.dispatchEvent(new Event(forbiddenResponseEvent));
        throw error;
    }

    const config: AuthRequestConfig | undefined = error.config;
    const authorization = config?.headers.get("Authorization");
    if (error.response?.status !== 401 || !config || typeof authorization !== "string" || !authorization.startsWith("Bearer ")) {
        throw error;
    }

    const rejectedToken = authorization.slice("Bearer ".length);
    if (config.retriedAfterUnauthorized) {
        invalidateAuthSession(rejectedToken);
        throw error;
    }

    const token = await getAccessToken(rejectedToken).catch(() => null);
    if (!token) {
        throw error;
    }

    config.retriedAfterUnauthorized = true;
    config.headers.set("Authorization", `Bearer ${token}`);
    return api.request(config);
});

export default api;
