import { afterEach, describe, expect, it, vi } from "vitest";
import api from "./api";
import { doctorService } from "./doctorService";
import { specializationService } from "./specializationService";
import { callService } from "./calls/callService";
vi.mock("../auth/keycloakClient", () => ({ getAccessToken: vi.fn(async () => null), invalidateAuthSession: vi.fn() }));
const originalAdapter = api.defaults.adapter;
afterEach(() => { api.defaults.adapter = originalAdapter; });

describe("paginated lists", () => {
  it.each([doctorService, specializationService])("loads reference records after the first backend page", async (service) => {
    const pages: number[] = [];
    api.defaults.adapter = async (config) => {
      const page = Number(config.params.page);
      pages.push(page);
      return { config, status: 200, statusText: "OK", headers: {}, data: {
        content: Array.from({ length: page === 0 ? 20 : 1 }, (_, i) => ({ id: page * 20 + i + 1 })),
        page, size: 20, totalElements: 21, totalPages: 2, last: page === 1,
      } };
    };
    expect(await service.getAll()).toHaveLength(21);
    expect(pages).toEqual([0, 1]);
  });

  it("does not return a misleading partial reference list if a later request fails", async () => {
    api.defaults.adapter = async (config) => {
      if (config.params.page === 1) throw new Error("Offline");
      return { config, status: 200, statusText: "OK", headers: {}, data: { content: [{ id: 1 }], page: 0, totalPages: 2, last: false } };
    };
    await expect(doctorService.getAll()).rejects.toThrow("Offline");
  });

  it("requests only the selected call page and keeps backend totals", async () => {
    api.defaults.adapter = async (config) => {
      expect(config.params).toMatchObject({ page: 4, size: 5 });
      return { config, status: 200, statusText: "OK", headers: {}, data: { content: [{ id: 21 }], page: 4, totalElements: 21, totalPages: 5 } };
    };
    expect(await callService.getPage(4, 5)).toMatchObject({ page: 4, totalElements: 21 });
  });
});
