import { expect, it } from "vitest";
import { ownDay } from "../../src/core/time";
import { addUse, forgetBefore, secondsUsed } from "../../src/core/usage";
import { at } from "./helpers";

it("splits use between quarter hours and adds it up again", () => {
  const usage = addUse({}, ["a.com", "b.com"], { start: at("2027-01-03 10:14"), end: at("2027-01-03 10:31") }, 0);
  expect(Object.values(usage).map((row) => row["a.com"])).toEqual([60, 900, 60]);
  expect(secondsUsed(usage, ["a.com"], ownDay(at("2027-01-03 12:00"), 0))).toBe(1020);
});

it("does not change the object it was given", () => {
  const first = addUse({}, ["a.com"], { start: at("2027-01-03 10:00"), end: at("2027-01-03 10:01") }, 0);
  const copy = structuredClone(first);
  addUse(first, ["a.com"], { start: at("2027-01-03 10:01"), end: at("2027-01-03 10:02") }, 0);
  expect(first).toEqual(copy);
});

it("gives nothing for an empty or backwards span", () => {
  expect(addUse({}, ["a.com"], { start: 10, end: 10 }, 0)).toEqual({});
  expect(addUse({}, ["a.com"], { start: 10, end: 5 }, 0)).toEqual({});
});

it("keeps use on its own side of the day start", () => {
  const usage = addUse({}, ["a.com"], { start: at("2027-01-04 02:50"), end: at("2027-01-04 03:10") }, 180);
  expect(secondsUsed(usage, ["a.com"], ownDay(at("2027-01-04 02:55"), 180))).toBe(600);
  expect(secondsUsed(usage, ["a.com"], ownDay(at("2027-01-04 03:05"), 180))).toBe(600);
});

it("cuts the quarter hour in which a day starts at an odd minute", () => {
  const usage = addUse({}, ["a.com"], { start: at("2027-01-04 00:00"), end: at("2027-01-04 00:20") }, 7);
  expect(Object.values(usage).map((row) => row["a.com"])).toEqual([7 * 60, 8 * 60, 5 * 60]);
  expect(secondsUsed(usage, ["a.com"], ownDay(at("2027-01-04 00:03"), 7))).toBe(7 * 60);
  expect(secondsUsed(usage, ["a.com"], ownDay(at("2027-01-04 00:12"), 7))).toBe(13 * 60);
});

it("forgets old use", () => {
  const usage = { ...addUse({}, ["a.com"], { start: at("2027-01-01 10:00"), end: at("2027-01-01 10:01") }, 0), ...addUse({}, ["a.com"], { start: at("2027-01-03 10:00"), end: at("2027-01-03 10:01") }, 0) };
  expect(Object.keys(forgetBefore(usage, at("2027-01-02 00:00")))).toHaveLength(1);
});
