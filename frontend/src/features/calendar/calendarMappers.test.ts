import { describe, expect, it } from "vitest";
import {
  mapAppointmentsToEvents,
  mapAvailabilityToEvents,
  mapDraftAppointmentToEvents,
  mapDraftRuleToEvents,
  mapOverridesToEvents,
  mapRulesToEvents,
  toVisibleRange,
} from "./calendarMappers";
import type { Appointment } from "../../types/scheduling/appointment";
import type { AvailabilitySlot } from "../../types/scheduling/availability";
import type { DoctorScheduleRule } from "../../types/scheduling/doctorScheduleRule";
import type { ScheduleOverride } from "../../types/scheduling/scheduleOverride";

const baseRule: DoctorScheduleRule = {
  id: 7,
  doctorId: 3,
  groupId: null,
  name: "Morning shift",
  recurrenceType: "RRULE",
  dtstartDate: "2026-05-26",
  untilDate: "2026-06-30",
  rrule: "FREQ=WEEKLY;BYDAY=TU,TH",
  startTime: "09:00:00",
  endTime: "13:00:00",
  endsNextDay: false,
  active: true,
  createdAt: "2026-05-26T10:00:00Z",
  updatedAt: "2026-05-26T10:00:00Z",
  dates: [],
};

describe("calendar event mappers", () => {
  it("maps recurring rules to FullCalendar RRULE events with display-only UNTIL", () => {
    const [event] = mapRulesToEvents([baseRule]);

    expect(event.id).toBe("rule-7");
    expect(event.rrule).toContain("DTSTART:20260526T090000");
    expect(event.rrule).toContain("RRULE:FREQ=WEEKLY;BYDAY=TU,TH;UNTIL=20260630T235959");
    expect(event.duration).toEqual({ minutes: 240 });
  });

  it("maps explicit-date overnight rules to next-day event ends", () => {
    const [event] = mapRulesToEvents([
      {
        ...baseRule,
        recurrenceType: "DATES",
        rrule: null,
        dates: ["2026-05-29"],
        startTime: "22:00",
        endTime: "02:00",
        endsNextDay: true,
      },
    ]);

    expect(event.start).toBe("2026-05-29T22:00:00");
    expect(event.end).toBe("2026-05-30T02:00:00");
  });

  it("maps closed overrides to background and visible marker events", () => {
    const override: ScheduleOverride = {
      id: 2,
      doctorId: 3,
      localDate: "2026-05-30",
      mode: "CLOSED",
      reason: "Conference",
      windows: [],
      createdAt: "2026-05-26T10:00:00Z",
      updatedAt: "2026-05-26T10:00:00Z",
    };

    const events = mapOverridesToEvents([override]);

    expect(events).toHaveLength(2);
    expect(events[0].display).toBe("background");
    expect(events[1].title).toBe("Closed: Conference");
  });

  it("maps appointments with patient labels and status colors", () => {
    const appointment: Appointment = {
      id: 11,
      doctorId: 3,
      doctorName: "Dr. Ana Horvat",
      callId: null,
      patientName: "Ivan Ilic",
      patientPhone: null,
      patientEmail: null,
      reason: null,
      source: "ADMIN",
      status: "CONFIRMED",
      startsAt: "2026-05-26T09:00:00+02:00",
      endsAt: "2026-05-26T09:30:00+02:00",
      localDate: "2026-05-26",
      idempotencyKey: null,
      cancelledAt: null,
      createdAt: "2026-05-26T08:00:00Z",
      updatedAt: "2026-05-26T08:00:00Z",
    };

    const [event] = mapAppointmentsToEvents([appointment]);

    expect(event.title).toBe("Ivan Ilic");
    expect(event.start).toBe(appointment.startsAt);
    expect(event.borderColor).toBe("#2563eb");
  });

  it("merges contiguous availability slots into silent background events", () => {
    const slots: AvailabilitySlot[] = [
      {
        doctorId: 3,
        doctorName: "Dr. Ana Horvat",
        specializationId: 1,
        specializationName: "Cardiology",
        startsAt: "2026-05-26T09:00:00+02:00",
        endsAt: "2026-05-26T09:30:00+02:00",
        durationMinutes: 30,
      },
      {
        doctorId: 3,
        doctorName: "Dr. Ana Horvat",
        specializationId: 1,
        specializationName: "Cardiology",
        startsAt: "2026-05-26T09:15:00+02:00",
        endsAt: "2026-05-26T09:45:00+02:00",
        durationMinutes: 30,
      },
      {
        doctorId: 3,
        doctorName: "Dr. Ana Horvat",
        specializationId: 1,
        specializationName: "Cardiology",
        startsAt: "2026-05-26T09:45:00+02:00",
        endsAt: "2026-05-26T10:15:00+02:00",
        durationMinutes: 30,
      },
    ];

    const events = mapAvailabilityToEvents(slots);
    const [event] = events;

    expect(events).toHaveLength(1);
    expect(event.title).toBe("");
    expect(event.start).toBe("2026-05-26T09:00:00+02:00");
    expect(event.end).toBe("2026-05-26T10:15:00+02:00");
  });

  it("maps selected draft rules to visible calendar events", () => {
    const events = mapDraftRuleToEvents({
      name: "Working hours",
      groupId: "",
      recurrenceType: "DATES",
      dtstartDate: "2026-05-26",
      untilDate: "2026-05-27",
      weekdays: [],
      dates: [],
      startTime: "10:00",
      endTime: "12:00",
      endsNextDay: false,
    });

    expect(events).toHaveLength(2);
    expect(events[0].extendedProps.kind).toBe("draft");
    expect(events[0].start).toBe("2026-05-26T10:00:00");
    expect(events[1].start).toBe("2026-05-27T10:00:00");
  });

  it("maps draft appointments to visible calendar events", () => {
    const [event] = mapDraftAppointmentToEvents(
      {
        localDate: "2026-05-26",
        startTime: "09:15",
        durationMinutes: 30,
        patientName: "Ivan Ilic",
        patientPhone: "",
        patientEmail: "",
        reason: "",
        idempotencyKey: "calendar-test-key",
      },
      "Europe/Zagreb",
    );

    expect(event.title).toBe("Ivan Ilic");
    expect(event.start).toBe("2026-05-26T09:15:00.000+02:00");
    expect(event.end).toBe("2026-05-26T09:45:00.000+02:00");
    expect(event.extendedProps.kind).toBe("appointment-draft");
  });

  it("derives local date and offset ranges in the selected doctor zone", () => {
    const range = toVisibleRange(new Date("2026-05-25T22:00:00Z"), new Date("2026-06-01T22:00:00Z"), "Europe/Zagreb");

    expect(range.fromDate).toBe("2026-05-26");
    expect(range.toDate).toBe("2026-06-01");
    expect(range.fromDateTime).toContain("+02:00");
  });
});
