import { describe, expect, it } from "vitest";
import { HttpError } from "../../src/http/httpError.ts";
import { parseRuleSet } from "../../src/sync/parseRuleSet.ts";
import { parseSync } from "../../src/sync/parseSync.ts";
import { sampleRules, sampleSync } from "../sampleSync.ts";

const minimal = { version: 1, timeZone: "UTC" };
const rule = { id: "a", name: "" };
const problemWith = (body: unknown) => {
  try {
    parseSync(body);
    return null;
  } catch (error) {
    return error instanceof HttpError ? error.detail : error;
  }
};

describe("the rules format", () => {
  it("comes out as it went in", () => {
    expect(parseRuleSet(sampleRules())).toEqual(sampleRules());
  });

  it("fills in what may be left out, as the phone does", () => {
    expect(parseRuleSet({ version: 1, rules: [{ ...rule, limit: { minutes: 5 } }] })).toEqual({
      version: 1,
      dayStartMinute: 0,
      paused: false,
      sections: [],
      rules: [
        {
          ...rule,
          enabled: true,
          apps: [],
          sites: [],
          includeCompanionSites: true,
          limit: { minutes: 5, byDay: {}, shared: true },
          blockedHours: [],
        },
      ],
    });
  });

  it("drops unknown fields", () => {
    expect(parseRuleSet({ version: 1, new: true, rules: [{ ...rule, new: 1 }] })).not.toHaveProperty("new");
    expect(parseSync({ ...minimal, new: [] })).not.toHaveProperty("new");
  });
});

describe("a sync says what is wrong", () => {
  const cases: [string, unknown, string][] = [
    ["not an object", [], "body: must be an object"],
    ["no version", { timeZone: "UTC" }, "version: must be 1"],
    ["a newer version", { ...minimal, version: 2 }, "version: must be 1"],
    ["newer rules", { ...minimal, rules: { version: 2 } }, "rules.version: must be 1"],
    ["no time zone", { version: 1 }, "timeZone: must be text"],
    ["an unknown time zone", { version: 1, timeZone: "Mars/Olympus" }, "timeZone: is not a known time zone"],
    ["a list that is none", { ...minimal, usage: {} }, "usage: must be a list"],
    ["too many rows", { ...minimal, usage: new Array(1001).fill(0) }, "usage: must have at most 1000 items"],
    [
      "a nameless target",
      { ...minimal, usage: [{ bucket: 1, target: "x", seconds: 1 }] },
      "usage[0].target: must start with app:, site: or section:",
    ],
    [
      "a target named after an object's own",
      { ...minimal, usage: [{ bucket: 1, target: "constructor:x", seconds: 1 }] },
      "usage[0].target: must start with app:, site: or section:",
    ],
    [
      "a path in a site",
      { ...minimal, usage: [{ bucket: 1, target: "site:a.example/b", seconds: 1 }] },
      "usage[0].target: has characters that don't belong there",
    ],
    [
      "half a second",
      { ...minimal, usage: [{ bucket: 1, target: "app:a", seconds: 0.5 }] },
      "usage[0].seconds: must be a whole number from 0 to 900",
    ],
    [
      "a line break in a target",
      { ...minimal, usage: [{ bucket: 1, target: "app:a\n", seconds: 1 }] },
      "usage[0].target: has characters that don't belong there",
    ],
    ["a name that is none", { ...minimal, appNames: { "a.b": 5 } }, "appNames[0]: must be text"],
    [
      "a limit over a day",
      { ...minimal, rules: { version: 1, rules: [{ ...rule, limit: { minutes: 1441 } }] } },
      "rules.rules[0].limit.minutes: must be a whole number from 0 to 1440",
    ],
    [
      "an unknown state",
      { ...minimal, health: { guard: "FINE", lastSeen: 1 } },
      "health.guard: must be one of RUNNING, PAUSED, OFF_BY_OWNER, NOT_SET_UP, STOPPED",
    ],
  ];
  it.each(cases)("%s", (_, body, problem) => expect(problemWith(body)).toBe(problem));

  it("and never repeats what was sent", () => {
    expect(problemWith({ ...minimal, health: { guard: "private words", lastSeen: 1 } })).not.toContain("private");
  });
});

it("takes hidden characters out of names instead of refusing them", () => {
  const strange = "\u202eGood\u0000\u200b\n\u2028 app\u{e0041}";
  const sync = parseSync({
    ...minimal,
    appNames: { "a.b": strange },
    rules: { version: 1, rules: [{ ...rule, name: strange }] },
  });
  expect(sync.appNames).toEqual([{ package: "a.b", label: "Good app" }]);
  expect(sync.rules?.rules[0]?.name).toBe("Good app");
});

it("accepts a full sync", () => {
  expect(parseSync(sampleSync())).toMatchObject({ timeZone: "Asia/Jerusalem", unlocks: [{ count: 4 }] });
});
