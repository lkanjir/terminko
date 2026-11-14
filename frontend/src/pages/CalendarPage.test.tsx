// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { AxiosError } from "axios";
import { afterEach, expect, it, vi } from "vitest";
import { AuthContext } from "../auth/AuthContext";
import api from "../services/api";
import CalendarPage from "./CalendarPage";
vi.mock("@fullcalendar/react", () => ({ default: () => null }));
vi.mock("../auth/keycloakClient", () => ({ getAccessToken: vi.fn(async () => "test-token"), invalidateAuthSession: vi.fn() }));
const originalAdapter = api.defaults.adapter;
afterEach(() => { cleanup(); api.defaults.adapter = originalAdapter; });
it("shows a booking conflict from a schedule update and preserves the edited rule", async () => {
  const doctor = { id: 1, fullName: "Test Doctor", isActive: true, timeZone: "Europe/Zagreb", defaultAppointmentMinutes: 30, specializations: [] };
  const rule = { id: 2, name: "Morning", groupId: null, recurrenceType: "RRULE", dtstartDate: "2026-11-14", untilDate: null, startTime: "09:00", endTime: "12:00", endsNextDay: false, rrule: "FREQ=WEEKLY;BYDAY=MO", dates: [], isActive: true };
  api.defaults.adapter = async (config) => {
    if (config.method === "put") throw new AxiosError("Conflict", undefined, config, undefined, {
      config, status: 400, statusText: "Bad Request", headers: {}, data: { message: "This change would invalidate existing appointments." },
    });
    const data = config.url === "/doctors" ? [doctor] : config.url?.endsWith("schedule-rules") ? [rule] : [];
    return { config, status: 200, statusText: "OK", headers: {}, data };
  };
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<AuthContext.Provider value={{ isAdmin: true, isAgent: false, isAuthenticated: true, isConfigured: true, token: "test-token", userName: "Admin", login: vi.fn(), logout: vi.fn(), refresh: vi.fn() }}>
    <QueryClientProvider client={client}><MemoryRouter><CalendarPage /></MemoryRouter></QueryClientProvider>
  </AuthContext.Provider>);
  fireEvent.click(await screen.findByRole("button", { name: /Morning/ }));
  const name = screen.getByLabelText("Name");
  fireEvent.change(name, { target: { value: "Edited morning" } });
  fireEvent.submit(name.closest("form")!);
  expect((await screen.findByRole("alert")).textContent).toContain("invalidate existing appointments");
  expect((name as HTMLInputElement).value).toBe("Edited morning");
  client.clear();
});
