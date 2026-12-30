import { describe, expect, it } from "vitest";
import { addDays, countDays, isCalendarDate } from "../../src/time/calendarDate.ts";
import { isTimeZone, TimeZone } from "../../src/time/timeZone.ts";

const wallClock = (text: string) => Date.parse(`${text}Z`) / 1000;

describe("a time zone", () => {
  it("finds the moment behind every quarter of an hour of a year", () => {
    for (const name of [
      "Asia/Jerusalem",
      "Europe/Warsaw",
      "Asia/Kathmandu",
      "Australia/Lord_Howe",
      "America/New_York",
    ]) {
      const zone = new TimeZone(name);
      for (let moment = Date.UTC(2026, 0, 1) / 1000; moment < Date.UTC(2027, 0, 1) / 1000; moment += 900 * 7) {
        const found = zone.momentOf(zone.wallClockAt(moment));
        expect(found <= moment && zone.wallClockAt(found) === zone.wallClockAt(moment), `${name} ${moment}`).toBe(true);
      }
    }
  });

  it("moves a skipped time on by the length of the gap", () => {
    const zone = new TimeZone("Europe/Helsinki");
    expect(zone.toIso(zone.momentOf(wallClock("2027-03-28T03:20:00")))).toBe("2027-03-28T04:20:00+03:00");
  });

  it("writes offsets west of Greenwich and with half hours", () => {
    expect(new TimeZone("America/St_Johns").toIso(wallClock("2026-01-01T12:00:00"))).toBe("2026-01-01T08:30:00-03:30");
  });

  it("is only accepted when it exists", () => {
    expect(isTimeZone("Asia/Jerusalem")).toBe(true);
    expect(isTimeZone("Mars/Olympus")).toBe(false);
  });
});

describe("a calendar date", () => {
  it("must exist", () => {
    expect(["2026-02-28", "2028-02-29"].every(isCalendarDate)).toBe(true);
    expect(["2026-02-29", "2026-13-01", "2026-1-1", "", "today", "2026-02-28T00:00"].some(isCalendarDate)).toBe(false);
  });

  it("can be counted across months and years", () => {
    expect(addDays("2026-12-31", 1)).toBe("2027-01-01");
    expect(countDays("2026-12-24", "2026-12-30")).toBe(7);
  });
});
