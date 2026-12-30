import { describe, expect, it } from "vitest";
import { closesAt, countedSites, nextClockChange } from "../../src/core/ahead";
import { ruleStatus } from "../../src/core/status";
import { at, EVERY_DAY, facts, rule, used } from "./helpers";

const evening = { days: EVERY_DAY, startMinute: 22 * 60, endMinute: 7 * 60 };

describe("closesAt", () => {
  const both = [rule({ limit: { minutes: 30, shared: true }, blockedHours: [evening] })];
  it("takes whichever comes first", () => {
    expect(closesAt("example.com", facts("2027-01-03 12:00", both))).toEqual({ at: at("2027-01-03 12:30"), kind: "limit" });
    expect(closesAt("www.example.com", facts("2027-01-03 21:45", both))).toEqual({ at: at("2027-01-03 22:00"), kind: "hours" });
  });
  it("knows that a limit starts again with the new day", () => {
    const limit = [rule({ limit: { minutes: 30, shared: true } })];
    expect(closesAt("example.com", facts("2027-01-03 23:45", limit))).toBeNull();
  });
  it("is null for other sites", () => expect(closesAt("other.com", facts("2027-01-03 12:00", both))).toBeNull());
});

it("counts only sites with a limit", () => {
  const rules = [rule({ sites: ["youtube.com", "music.youtube.com"], limit: { minutes: 5, shared: false } }), rule({ blockedHours: [evening] })];
  expect(countedSites("music.youtube.com", facts("2027-01-03 12:00", rules))).toEqual(["music.youtube.com", "youtube.com"]);
  expect(countedSites("example.com", facts("2027-01-03 12:00", rules))).toEqual([]);
});

it("finds the next change by the clock", () => {
  const rules = [rule({ blockedHours: [evening] })];
  expect(nextClockChange(facts("2027-01-03 12:00", rules))).toBe(at("2027-01-03 22:00"));
  expect(nextClockChange(facts("2027-01-03 22:00", rules))).toBe(at("2027-01-04 07:00"));
  expect(nextClockChange(facts("2027-01-03 12:00", [rule({ limit: { minutes: 1, shared: true } })]))).toBe(at("2027-01-04 00:00"));
  expect(nextClockChange(facts("2027-01-03 12:00", []))).toBeNull();
});

describe("ruleStatus", () => {
  const limit = rule({ sites: ["a.com", "b.com"], limit: { minutes: 30, shared: false } });
  it("shows the smallest time left among the open sites", () => {
    const usage = { ...used("2027-01-03 10:00", "a.com", 30), ...used("2027-01-03 11:00", "b.com", 10) };
    expect(ruleStatus(limit, facts("2027-01-03 12:00", [limit], usage))).toMatchObject({ state: "open", secondsLeft: 1200 });
  });
  it("is blocked only when every site is", () => {
    const usage = { ...used("2027-01-03 10:00", "a.com", 30), ...used("2027-01-03 11:00", "b.com", 30) };
    expect(ruleStatus(limit, facts("2027-01-03 12:00", [limit], usage))).toEqual({ state: "blocked", until: at("2027-01-04 00:00") });
  });
});
