import { describe, expect, it } from "vitest";
import type { DayStartChange } from "../../src/rules/ruleSet.ts";
import { OwnerDays } from "../../src/time/ownerDays.ts";
import { TimeZone } from "../../src/time/timeZone.ts";

const JERUSALEM = new TimeZone("Asia/Jerusalem");
const HOUR = 3600;

/** Local time in [zone], such as `2026-12-30T03:00`. */
const at = (local: string, zone = JERUSALEM) => zone.momentOf(Date.parse(`${local}:00Z`) / 1000);
const midnight = new OwnerDays(JERUSALEM, 0);
const threeAm = new OwnerDays(JERUSALEM, 180);

describe("the owner's day", () => {
  it("is still yesterday before the start hour", () => {
    const day = threeAm.dayAt(at("2026-12-30T02:59"));
    expect(day).toEqual({ date: "2026-12-29", start: at("2026-12-29T03:00"), end: at("2026-12-30T03:00") });
  });

  it("starts exactly at the start hour", () => {
    expect(threeAm.dayAt(at("2026-12-30T03:00")).date).toBe("2026-12-30");
  });

  it("has 23 or 25 hours when the clock changes", () => {
    const spring = midnight.dayAt(at("2027-03-26T12:00"));
    const autumn = midnight.dayAt(at("2026-10-25T12:00"));
    expect((spring.end - spring.start) / HOUR).toBe(23);
    expect((autumn.end - autumn.start) / HOUR).toBe(25);
  });

  it("starts at the next real minute when the clock skips the start hour", () => {
    const day = new OwnerDays(JERUSALEM, 150).dayAt(at("2027-03-26T12:00"));
    expect(JERUSALEM.toIso(day.start)).toBe("2027-03-26T03:30:00+03:00");
  });

  it("starts at the first of two equal hours when the clock goes back", () => {
    const day = new OwnerDays(JERUSALEM, 90).dayAt(at("2026-10-25T12:00"));
    expect(JERUSALEM.toIso(day.start)).toBe("2026-10-25T01:30:00+03:00");
  });

  it("follows local time on a trip", () => {
    const warsaw = new TimeZone("Europe/Warsaw");
    const moment = at("2026-12-30T03:30");
    expect(threeAm.dayAt(moment).date).toBe("2026-12-30");
    expect(new OwnerDays(warsaw, 180).dayAt(moment).date).toBe("2026-12-29");
  });
});

describe("after the start hour was changed", () => {
  const todayEndsAt = at("2026-12-31T00:00");

  it("a short gap makes today longer", () => {
    const days = new OwnerDays(JERUSALEM, 180, { previousMinute: 0, todayEndsAt });
    const long = { date: "2026-12-30", start: at("2026-12-30T00:00"), end: at("2026-12-31T03:00") };
    expect(days.dayAt(at("2026-12-30T23:00"))).toEqual(long);
    expect(days.dayAt(at("2026-12-31T02:59"))).toEqual(long);
    expect(days.dayAt(at("2026-12-31T03:00")).start).toBe(at("2026-12-31T03:00"));
  });

  it("a long gap becomes a day of its own", () => {
    const days = new OwnerDays(JERUSALEM, 23 * 60, { previousMinute: 0, todayEndsAt });
    expect(days.dayAt(at("2026-12-30T23:30")).end).toBe(todayEndsAt);
    const between = days.dayAt(at("2026-12-31T12:00"));
    expect([between.start, between.end]).toEqual([todayEndsAt, at("2026-12-31T23:00")]);
  });

  it("earlier days keep the old start hour", () => {
    const days = new OwnerDays(JERUSALEM, 180, { previousMinute: 0, todayEndsAt });
    expect(days.dayAt(at("2026-12-20T12:00")).start).toBe(at("2026-12-20T00:00"));
  });

  it("days have no holes and no overlaps", () => {
    for (let from = 0; from < 1440; from += 180) {
      for (let to = 0; to < 1440; to += 75) {
        const today = new OwnerDays(JERUSALEM, from).dayAt(at("2026-12-30T10:20"));
        const change: DayStartChange = { previousMinute: from, todayEndsAt: today.end };
        const listed = new OwnerDays(JERUSALEM, to, change).between("2026-12-26", "2027-01-03");
        listed.slice(1).forEach((day, i) => expect(day.start, `from ${from} to ${to}`).toBe(listed[i]?.end));
        const changed = listed.filter(({ start, end }) => end - start !== 24 * HOUR);
        expect(changed.length, `from ${from} to ${to}`).toBeLessThanOrEqual(1);
        changed.forEach(({ start, end }) => {
          expect(end - start).toBeGreaterThanOrEqual(12 * HOUR);
          expect(end - start).toBeLessThan(36 * HOUR);
        });
      }
    }
  });
});

it("lists days by the date on which they start", () => {
  const dates = threeAm.between("2026-12-28", "2026-12-30").map(({ date }) => date);
  expect(dates).toEqual(["2026-12-28", "2026-12-29", "2026-12-30"]);
});

it("ends its list even when the change on file makes no sense", () => {
  for (const todayEndsAt of [0, 1, 4_102_444_800]) {
    const days = new OwnerDays(JERUSALEM, 1439, { previousMinute: 0, todayEndsAt });
    expect(days.between("2026-12-01", "2026-12-30").length).toBeGreaterThan(28);
  }
});
