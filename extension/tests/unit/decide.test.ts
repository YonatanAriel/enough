import { describe, expect, it } from "vitest";
import { blockedSites, blockOf } from "../../src/core/decide";
import type { Facts } from "../../src/core/decide";
import { at, EVERY_DAY, facts, rule, used } from "./helpers";

const page = (host: string, path = "/") => ({ host, path });
const until = (f: Facts, host = "example.com") => {
  const block = blockOf(page(host), f);
  return block && block.kind !== "section" ? block.until : undefined;
};
const night = { days: EVERY_DAY, startMinute: 22 * 60, endMinute: 7 * 60 };

describe("blocked hours", () => {
  const rules = [rule({ blockedHours: [night] })];

  it("starts and ends on the minute, across midnight", () => {
    expect(until(facts("2027-01-03 21:59:59", rules))).toBeUndefined();
    expect(until(facts("2027-01-03 22:00", rules))).toBe(at("2027-01-04 07:00"));
    expect(until(facts("2027-01-04 06:59:59", rules))).toBe(at("2027-01-04 07:00"));
    expect(until(facts("2027-01-04 07:00", rules))).toBeUndefined();
  });

  it("belongs to the day it starts on, also from Saturday into Sunday", () => {
    const saturday = [rule({ blockedHours: [{ ...night, days: ["SATURDAY"] }] })];
    expect(until(facts("2027-01-03 03:00", saturday))).toBe(at("2027-01-03 07:00"));
    expect(until(facts("2027-01-03 23:00", saturday))).toBeUndefined();
  });

  it("reads an equal start and end as 24 hours", () => {
    const allDay = [rule({ blockedHours: [{ days: ["SUNDAY"], startMinute: 0, endMinute: 0 }] })];
    expect(until(facts("2027-01-03 12:00", allDay))).toBe(at("2027-01-04 00:00"));
  });

  it("joins stretches that touch, and says never when they never stop", () => {
    const two = [
      rule({ id: "a", blockedHours: [night] }),
      rule({ id: "b", blockedHours: [{ days: EVERY_DAY, startMinute: 6 * 60, endMinute: 9 * 60 }] }),
    ];
    expect(until(facts("2027-01-03 23:00", two))).toBe(at("2027-01-04 09:00"));
    const always = [rule({ blockedHours: [{ days: EVERY_DAY, startMinute: 0, endMinute: 0 }] })];
    expect(until(facts("2027-01-03 12:00", always))).toBeNull();
  });

  it("keeps wall-clock times on daylight-saving nights", () => {
    // Israel moves its clocks forward on Friday 26 March 2027 at 02:00.
    expect(until(facts("2027-03-25 23:00", rules))).toBe(at("2027-03-26 07:00"));
    expect(until(facts("2027-10-30 23:00", rules))).toBe(at("2027-10-31 07:00"));
  });
});

describe("daily limit", () => {
  const limited = (part = {}) => [rule({ limit: { minutes: 30, shared: true, ...part } })];

  it("blocks when the time is used up, until the owner's next day", () => {
    const usage = used("2027-01-03 10:00", "example.com", 30);
    expect(until(facts("2027-01-03 12:00", limited(), usage))).toBe(at("2027-01-04 00:00"));
    expect(until(facts("2027-01-03 12:00", limited({ minutes: 31 }), usage))).toBeUndefined();
  });

  it("counts from the owner's own start hour", () => {
    const usage = used("2027-01-04 01:00", "example.com", 30);
    const day = { dayStartMinute: 180 };
    expect(until(facts("2027-01-04 02:00", limited(), usage, day))).toBe(at("2027-01-04 03:00"));
    expect(until(facts("2027-01-04 03:00", limited(), usage, day))).toBeUndefined();
  });

  it("uses the weekday on which the owner's day started", () => {
    const usage = used("2027-01-04 01:00", "example.com", 30);
    const rules = limited({ byDay: { SUNDAY: 45 } });
    expect(until(facts("2027-01-04 02:00", rules, usage, { dayStartMinute: 180 }))).toBeUndefined();
    expect(until(facts("2027-01-04 02:00", rules, usage))).toBe(at("2027-01-05 00:00"));
  });

  it("treats zero minutes as always blocked", () => {
    expect(until(facts("2027-01-03 12:00", limited({ minutes: 0 })))).toBeNull();
  });

  it("shares one time, or gives each site its own", () => {
    const usage = { ...used("2027-01-03 10:00", "a.com", 20), ...used("2027-01-03 11:00", "b.com", 15) };
    const both = (shared: boolean) => [rule({ sites: ["a.com", "b.com"], limit: { minutes: 30, shared } })];
    expect(blockedSites(facts("2027-01-03 12:00", both(true), usage))).toEqual(["a.com", "b.com"]);
    expect(blockedSites(facts("2027-01-03 12:00", both(false), usage))).toEqual([]);
  });

  it("does not count a subdomain twice in a shared time", () => {
    const usage = used("2027-01-03 10:00", "youtube.com", 20);
    Object.values(usage)[0]!["music.youtube.com"] = 20 * 60;
    const rules = [rule({ sites: ["youtube.com", "music.youtube.com"], limit: { minutes: 30, shared: true } })];
    expect(blockedSites(facts("2027-01-03 12:00", rules, usage))).toEqual([]);
  });
});

describe("several rules", () => {
  it("lets the strictest win and names it", () => {
    const usage = used("2027-01-03 10:00", "example.com", 30);
    const rules = [
      rule({ id: "hours", blockedHours: [{ days: EVERY_DAY, startMinute: 11 * 60, endMinute: 13 * 60 }] }),
      rule({ id: "limit", limit: { minutes: 30, shared: true } }),
    ];
    const block = blockOf(page("example.com"), facts("2027-01-03 12:00", rules, usage));
    expect(block).toMatchObject({ kind: "limit", rule: { id: "limit" }, until: at("2027-01-04 00:00") });
  });
  it("ignores rules that are switched off", () => {
    expect(until(facts("2027-01-03 23:00", [rule({ enabled: false, blockedHours: [night] })]))).toBeUndefined();
  });
});

describe("sections", () => {
  const f = facts("2027-01-03 12:00", [], {}, { sections: ["INSTAGRAM_REELS", "YOUTUBE_SHORTS"] });
  it.each([
    ["www.instagram.com", "/reels/abc", true],
    ["instagram.com", "/Reels", true],
    ["www.youtube.com", "/%73horts/x", true],
    ["www.youtube.com", "//shorts/x", true],
    ["www.youtube.com", "/%zz/x", false],
    ["www.instagram.com", "/reel/abc", false],
    ["www.instagram.com", "/stories/x", false],
    ["m.youtube.com", "/shorts/x", true],
    ["www.youtube.com", "/watch", false],
    ["example.com", "/reels", false],
  ])("%s%s", (host, path, blocked) => expect(blockOf(page(host, path), f) !== null).toBe(blocked));
});
