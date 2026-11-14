import { describe, expect, it } from "vitest";
import {
  appointmentStatusActions,
  buildAppointmentPayload,
  durationFromSelection,
  emptyAppointmentFormValues,
  validateAppointmentForm,
} from "./appointmentForms";
import { DateTime } from "luxon";

describe("calendar appointment forms", () => {
  it("builds confirmed appointments in the doctor timezone and leaves source to the backend", () => {
    const payload = buildAppointmentPayload(
      {
        ...emptyAppointmentFormValues("2026-05-26", 30),
        startTime: "09:15",
        patientName: " Ivan Ilic ",
        patientPhone: " ",
        patientEmail: " ivan@example.com ",
        reason: " Control ",
        idempotencyKey: "calendar-test-key",
      },
      3,
      "Europe/Zagreb",
    );

    expect(payload).toMatchObject({
      doctorId: 3,
      startsAt: "2026-05-26T09:15:00.000+02:00",
      durationMinutes: 30,
      patientName: "Ivan Ilic",
      patientPhone: undefined,
      patientEmail: "ivan@example.com",
      reason: "Control",
      status: "CONFIRMED",
      idempotencyKey: "calendar-test-key",
    });
    expect(payload).not.toHaveProperty("source");
  });

  it("omits an empty optional email from the API request", () => {
    const payload = buildAppointmentPayload({
      ...emptyAppointmentFormValues("2026-05-26", 30),
      patientEmail: " ",
    }, 3, "Europe/Zagreb");
    expect(JSON.parse(JSON.stringify(payload))).not.toHaveProperty("patientEmail");
  });

  it("requires either patient name or phone", () => {
    const values = {
      ...emptyAppointmentFormValues("2026-05-26", 30),
      patientName: "",
      patientPhone: "",
    };

    expect(validateAppointmentForm(values)).toBe("Enter a patient name or phone number.");
  });

  it("uses the selected duration when it is valid and falls back otherwise", () => {
    const start = DateTime.fromISO("2026-05-26T09:00:00+02:00");

    expect(durationFromSelection(start, start.plus({ minutes: 45 }), 30)).toBe(45);
    expect(durationFromSelection(start, start.plus({ minutes: 243 }), 30)).toBe(30);
  });

  it("exposes backend-compatible status actions", () => {
    expect(appointmentStatusActions("PENDING").map((action) => action.status)).toEqual(["CONFIRMED", "CANCELLED"]);
    expect(appointmentStatusActions("CONFIRMED").map((action) => action.status)).toEqual(["CANCELLED", "COMPLETED", "NO_SHOW"]);
    expect(appointmentStatusActions("COMPLETED")).toEqual([]);
  });
});
