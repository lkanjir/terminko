import { AxiosError, type InternalAxiosRequestConfig } from "axios";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { getAccessToken, invalidateAuthSession } from "../auth/keycloakClient";
import api, { forbiddenResponseEvent } from "./api";

vi.mock("../auth/keycloakClient", () => ({
    getAccessToken: vi.fn(),
    invalidateAuthSession: vi.fn(),
}));

function response(config: InternalAxiosRequestConfig, status: number) {
    return { config, status, data: {}, headers: {}, statusText: "" };
}

function rejectRequest(config: InternalAxiosRequestConfig, status: number) {
    return new AxiosError("API request failed", undefined, config, undefined, response(config, status));
}

describe("API authentication", () => {
    beforeEach(() => {
        vi.mocked(getAccessToken).mockImplementation(async (rejectedToken) =>
            rejectedToken ? "refreshed-token" : "current-token",
        );
    });

    afterEach(() => {
        vi.resetAllMocks();
        vi.unstubAllGlobals();
    });

    it("sends the access token and retries a 401 with the refreshed token", async () => {
        const adapter = vi.fn(async (config: InternalAxiosRequestConfig) => {
            if (config.headers.get("Authorization") === "Bearer current-token") {
                throw rejectRequest(config, 401);
            }

            return response(config, 200);
        });

        const result = await api.get("/doctors", { adapter });

        expect(result.config.headers.get("Authorization")).toBe("Bearer refreshed-token");
        expect(adapter).toHaveBeenCalledTimes(2);
        expect(getAccessToken).toHaveBeenNthCalledWith(1);
        expect(getAccessToken).toHaveBeenNthCalledWith(2, "current-token");
        expect(invalidateAuthSession).not.toHaveBeenCalled();
    });

    it("invalidates the rejected session after one unsuccessful retry", async () => {
        const adapter = vi.fn(async (config: InternalAxiosRequestConfig) => {
            throw rejectRequest(config, 401);
        });

        await expect(api.get("/doctors", { adapter })).rejects.toMatchObject({ status: 401 });

        expect(adapter).toHaveBeenCalledTimes(2);
        expect(invalidateAuthSession).toHaveBeenCalledOnce();
        expect(invalidateAuthSession).toHaveBeenCalledWith("refreshed-token");
    });

    it("reports a 403 without refreshing or invalidating the session", async () => {
        const events = new EventTarget();
        const onForbidden = vi.fn();
        events.addEventListener(forbiddenResponseEvent, onForbidden);
        vi.stubGlobal("window", events);

        await expect(api.get("/doctors", {
            adapter: async (config) => {
                throw rejectRequest(config, 403);
            },
        })).rejects.toMatchObject({ status: 403 });

        expect(onForbidden).toHaveBeenCalledOnce();
        expect(getAccessToken).toHaveBeenCalledOnce();
        expect(invalidateAuthSession).not.toHaveBeenCalled();
    });
});
