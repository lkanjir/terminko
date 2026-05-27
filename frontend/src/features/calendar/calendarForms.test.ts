import { describe, expect, it } from "vitest";
import { buildRulePayload, buildWeeklyRrule, emptyRuleFormValues, type WeekdayCode } from "./calendarForms";

describe("calendar rule forms", () => {
  it("builds weekly RRULE payloads without COUNT or UNTIL", () => {
    const values = {
      ...emptyRuleFormValues("2026-05-26", "Europe/Zagreb"),
      weekdays: ["MO", "WE", "FR"] as WeekdayCode[],
      untilDate: "2026-08-31",
    };

    const payload = buildRulePayload(values);

    expect(payload.recurrenceType).toBe("RRULE");
    expect(payload.rrule).toBe("FREQ=WEEKLY;BYDAY=MO,WE,FR");
    expect(payload.untilDate).toBe("2026-08-31");
    expect(payload.rrule).not.toContain("UNTIL");
    expect(payload.rrule).not.toContain("COUNT");
  });

  it("preserves explicit dates for DATES rules", () => {
    const payload = buildRulePayload({
      ...emptyRuleFormValues("2026-05-26", "Europe/Zagreb"),
      recurrenceType: "DATES",
      dates: ["2026-05-26", "2026-05-28"],
      weekdays: [],
    });

    expect(payload.recurrenceType).toBe("DATES");
    expect(payload.rrule).toBeNull();
    expect(payload.dates).toEqual(["2026-05-26", "2026-05-28"]);
  });

  it("expands a DATES rule range when no explicit dates are selected", () => {
    const payload = buildRulePayload({
      ...emptyRuleFormValues("2026-05-26", "Europe/Zagreb"),
      recurrenceType: "DATES",
      untilDate: "2026-05-28",
      dates: [],
      weekdays: [],
    });

    expect(payload.dates).toEqual(["2026-05-26", "2026-05-27", "2026-05-28"]);
  });

  it("keeps weekday order stable for generated weekly RRULEs", () => {
    expect(buildWeeklyRrule(["FR", "MO", "WE"])).toBe("FREQ=WEEKLY;BYDAY=MO,WE,FR");
  });
});
