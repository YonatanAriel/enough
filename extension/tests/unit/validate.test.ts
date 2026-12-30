import { describe, expect, it } from "vitest";
import { joinPolicy } from "../../src/core/policy";
import { emptyRuleSet } from "../../src/core/types";
import { readRuleSet } from "../../src/core/validate";

const example = () => ({
  version: 1,
  updatedAt: "2026-12-30T01:00:00Z",
  dayStartMinute: 180,
  paused: false,
  sections: ["INSTAGRAM_REELS", "SOMETHING_NEW"],
  rules: [
    {
      id: "b1",
      name: "Evening",
      enabled: true,
      apps: ["com.instagram.android"],
      sites: ["instagram.com", "news.example"],
      includeCompanionSites: true,
      limit: { minutes: 30, byDay: { FRIDAY: 45 }, shared: true },
      blockedHours: [{ days: ["SUNDAY", "MONDAY"], startMinute: 1320, endMinute: 420 }],
    },
  ],
});
const change = (edit: (value: any) => void) => {
  const value = example();
  edit(value);
  return readRuleSet(value);
};

describe("readRuleSet", () => {
  it("reads the example of the shared format and leaves out what it doesn't know", () => {
    const result = readRuleSet(example());
    expect(result).toMatchObject({ ruleSet: { dayStartMinute: 180, sections: ["INSTAGRAM_REELS"] } });
    expect(JSON.stringify(result)).not.toContain("com.instagram.android");
  });

  it("refuses a newer version", () => {
    expect(change((v) => (v.version = 2))).toEqual({ problem: "newerVersion" });
  });

  it.each<[string, (value: any) => void]>([
    ["no version", (v) => delete v.version],
    ["rules that are not a list", (v) => (v.rules = {})],
    ["a rule with no limit and no hours", (v) => { delete v.rules[0].limit; delete v.rules[0].blockedHours; }],
    ["a pattern instead of a site", (v) => (v.rules[0].sites = ["*"])],
    ["a script address", (v) => (v.rules[0].sites = ["javascript:alert(1)"])],
    ["a negative limit", (v) => (v.rules[0].limit.minutes = -1)],
    ["a limit that is not a number", (v) => (v.rules[0].limit.minutes = "30")],
    ["an hour past midnight", (v) => (v.rules[0].blockedHours[0].endMinute = 1440)],
    ["an unknown weekday", (v) => (v.rules[0].blockedHours[0].days = ["FUNDAY"])],
    ["a huge name", (v) => (v.rules[0].name = "x".repeat(10_000))],
    ["too many rules", (v) => (v.rules = Array.from({ length: 51 }, (_, id) => ({ ...v.rules[0], id: String(id) })))],
    ["two rules with one id", (v) => v.rules.push(v.rules[0])],
    ["too many sites", (v) => (v.rules[0].sites = Array.from({ length: 201 }, (_, id) => `a${id}.com`))],
    ["too many hours", (v) => (v.rules[0].blockedHours = Array(15).fill(v.rules[0].blockedHours[0]))],
    ["days that are not a table", (v) => (v.rules[0].limit.byDay = "FRIDAY")],
  ])("refuses %s", (_, edit) => expect(change(edit)).toEqual({ problem: "badAnswer" }));

  it.each([null, undefined, "text", 5, []])("refuses %j", (value) => expect(readRuleSet(value)).toEqual({ problem: "badAnswer" }));
});

describe("joinPolicy", () => {
  const phone = () => {
    const result = readRuleSet(example());
    if ("problem" in result) throw new Error(result.problem);
    return result.ruleSet;
  };
  const laptop = { ...emptyRuleSet(), sections: ["YOUTUBE_SHORTS" as const], dayStartMinute: 60 };

  it("adds the phone's rules and uses the phone's day", () => {
    const policy = joinPolicy(laptop, phone());
    expect(policy).toMatchObject({ dayStartMinute: 180, sections: ["YOUTUBE_SHORTS", "INSTAGRAM_REELS"] });
    expect(policy.rules.map((rule) => rule.origin)).toEqual(["phone"]);
  });
  it("leaves the phone's rules out while the phone is paused", () => {
    expect(joinPolicy(laptop, { ...phone(), paused: true })).toMatchObject({ rules: [], sections: ["YOUTUBE_SHORTS"] });
  });
  it("leaves out rules that have only apps", () => {
    const set = phone();
    set.rules[0]!.sites = [];
    expect(joinPolicy(laptop, set).rules).toEqual([]);
  });
});
