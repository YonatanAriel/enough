import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";
import { RULE_LIMITS } from "../../src/sync/limits.ts";
import { parseRuleSet } from "../../src/sync/parseRuleSet.ts";
import { INSTAGRAM } from "../sampleSync.ts";

const KOTLIN_FILE = new URL("../../../core/src/main/kotlin/enough/core/rules/RuleLimits.kt", import.meta.url);

const siteList = (count: number, name = "s") => Array.from({ length: count }, (_, i) => `${name}${i}.example`);
const rule = (id: number, more: object = {}) => ({ id: `r${id}`, name: "", limit: { minutes: 5 }, ...more });
const hours = { days: ["MONDAY"], startMinute: 0, endMinute: 60 };
const read = (rules: object[]) => () => parseRuleSet({ version: 1, rules });
const many = (count: number, more: object = {}) => Array.from({ length: count }, (_, i) => rule(i, more));

it("has the numbers of the phone app", () => {
  const source = readFileSync(KOTLIN_FILE, "utf8");
  const numberOf = (name: string) => Number(new RegExp(`const val ${name} = (\\d+)$`, "m").exec(source)?.[1]);
  expect(RULE_LIMITS).toEqual({
    rules: numberOf("RULES"),
    targetsPerRule: numberOf("APPS_IN_RULE"),
    sites: numberOf("SITES"),
    blockedHoursPerRule: numberOf("HOURS_IN_RULE"),
  });
  expect(numberOf("SITES_IN_RULE")).toBe(numberOf("APPS_IN_RULE"));
});

describe("everything up to the limit fits, and one more doesn't", () => {
  it("in the number of rules", () => {
    expect(read(many(50))).not.toThrow();
    expect(read(many(51))).toThrow("must have at most 50 items");
  });

  it("in the blocked hours of a rule", () => {
    expect(read([rule(1, { blockedHours: Array(14).fill(hours) })])).not.toThrow();
    expect(read([rule(1, { blockedHours: Array(15).fill(hours) })])).toThrow("must have at most 14 items");
  });

  it("in the sites of a rule, with those of its apps", () => {
    const apps = [INSTAGRAM];
    expect(read([rule(1, { sites: siteList(199), apps })])).not.toThrow();
    expect(read([rule(1, { sites: siteList(200), apps })])).toThrow("at most 200 sites, with those of its apps");
    expect(read([rule(1, { sites: siteList(200), apps, includeCompanionSites: false })])).not.toThrow();
  });

  it("in the sites of all rules", () => {
    const full = many(5, { sites: siteList(200) });
    expect(read(full)).not.toThrow();
    expect(read([...full, rule(9, { sites: siteList(1) })])).toThrow("at most 1000 sites together");
  });
});
