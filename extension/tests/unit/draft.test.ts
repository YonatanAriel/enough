import { describe, expect, it } from "vitest";
import { draftOf, ruleOf, type Draft } from "../../src/ui/options/editor/draft";
import { bandParts, minuteAt, partOf } from "../../src/ui/options/editor/band-position";
import { rule } from "./helpers";

const draft = (part: Partial<Draft>): Draft => ({ ...draftOf(null), pending: "example.com", limitOn: true, minutes: "30", ...part });

describe("ruleOf", () => {
  it("adds an address that was typed and never added", () => {
    expect(ruleOf(draft({ pending: "https://www.a.com/x, b.com a.com" }))).toMatchObject({ rule: { sites: ["a.com", "b.com"] } });
  });

  it.each<[string, Partial<Draft>, string]>([
    ["no site", { pending: "" }, "noSites"],
    ["a bad address", { pending: "hello" }, "invalid"],
    ["a shared ending", { pending: "co.il" }, "tooBroad"],
    ["a pasted list that is too long", { pending: Array.from({ length: 201 }, (_, id) => `a${id}.com`).join(" ") }, "tooManySites"],
    ["neither limit nor hours", { limitOn: false }, "noTimes"],
    ["hours without days", { hoursOn: true }, "noDays"],
    ["an empty limit", { minutes: "" }, "badMinutes"],
    ["a limit longer than a day", { minutes: "1441" }, "badMinutes"],
    ["a limit with a fraction", { minutes: "1.5" }, "badMinutes"],
    ["a bad limit on one day", { byDayOn: true, byDay: { FRIDAY: "x" } }, "badMinutes"],
  ])("refuses %s", (_, part, kind) => expect(ruleOf(draft(part))).toMatchObject({ problem: { kind } }));

  it("keeps only the days that were filled in", () => {
    expect(ruleOf(draft({ byDayOn: true, byDay: { FRIDAY: "45", SUNDAY: " " } }))).toMatchObject({ rule: { limit: { byDay: { FRIDAY: 45 } } } });
  });

  it("gives back the rule it was opened with", () => {
    const { origin: _, ...original } = rule({
      limit: { minutes: 30, byDay: { FRIDAY: 45 }, shared: false },
      blockedHours: [{ days: ["SUNDAY"], startMinute: 60, endMinute: 120 }],
    });
    expect(ruleOf(draftOf(original))).toEqual({ rule: original });
  });
});

describe("the band in the editor", () => {
  it("starts at the owner's day start and snaps to quarter hours", () => {
    expect(partOf(180, 180)).toBe(0);
    expect(minuteAt(0.5, 180)).toBe(15 * 60);
    expect(minuteAt(0.501, 0)).toBe(12 * 60);
    expect(minuteAt(1, 0)).toBe(0);
    expect(minuteAt(-3, 0)).toBe(0);
  });
  it("splits hours that run over its end", () => {
    const night = { days: [], startMinute: 18 * 60, endMinute: 6 * 60 };
    expect(bandParts(night, 0)).toEqual([{ from: 0.75, to: 1 }, { from: 0, to: 0.25 }]);
    expect(bandParts(night, 6 * 60)).toEqual([{ from: 0.5, to: 1 }]);
    expect(bandParts({ days: [], startMinute: 60, endMinute: 60 }, 0)).toHaveLength(2);
  });
});
