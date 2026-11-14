import { describe, expect, it } from "vitest";
import { buildAppointmentDetailsPayload, buildReschedulePayload } from "./appointmentUpdates";

describe("appointment updates", () => {
  it("sends all four detail keys and clears empty values", () => {
    expect(buildAppointmentDetailsPayload({
      patientName: "  ",
      patientPhone: " +385123 ",
      patientEmail: " ",
      reason: " Check-up ",
    })).toStrictEqual({
      patientName: null,
      patientPhone: "+385123",
      patientEmail: null,
      reason: "Check-up",
    });
  });

  it("interprets a manual start time in the target doctor's zone", () => {
    expect(buildReschedulePayload({
      doctorId: 7,
      zone: "America/New_York",
      localDate: "2026-07-03",
      startTime: "10:15",
      durationMinutes: 45,
      selectedSlot: null,
    })).toStrictEqual({
      doctorId: 7,
      startsAt: "2026-07-03T10:15:00.000-04:00",
      durationMinutes: 45,
    });
  });

  it("rejects nonexistent or unaligned local times", () => {
    const request = {
      doctorId: 7,
      zone: "Europe/Zagreb",
      localDate: "2026-03-29",
      durationMinutes: 30,
      selectedSlot: null,
    };
    expect(buildReschedulePayload({ ...request, startTime: "02:30" })).toBeNull();
    expect(buildReschedulePayload({ ...request, startTime: "12:31" })).toBeNull();
    expect(buildReschedulePayload({ ...request, startTime: "12:05" })).toBeNull();
  });

  it("preserves the offset of a selected slot during a daylight-saving overlap", () => {
    const request = {
      doctorId: 7,
      zone: "Europe/Zagreb",
      localDate: "2026-10-25",
      startTime: "02:30",
      durationMinutes: 30,
    };
    expect(buildReschedulePayload({ ...request, selectedSlot: "2026-10-25T02:30:00+02:00" })?.startsAt)
      .toBe("2026-10-25T02:30:00.000+02:00");
    expect(buildReschedulePayload({ ...request, selectedSlot: "2026-10-25T02:30:00+01:00" })?.startsAt)
      .toBe("2026-10-25T02:30:00.000+01:00");
  });
});
