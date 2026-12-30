import { parseSite } from "./sites";
import { DAY_MINUTES } from "./time";
import { SECTION_IDS, WEEKDAYS, type BlockedHours, type DailyLimit, type Rule, type RuleSet, type Weekday } from "./types";

export type RuleSetProblem = "newerVersion" | "badAnswer";
export type RuleSetResult = { ruleSet: RuleSet } | { problem: RuleSetProblem };

/** Far more than a person needs, and few enough to decide in no time. */
export const MAX_SITES = 200;
export const MAX_HOURS = 14;
const MAX_RULES = 50;
const MAX_ALL_SITES = 1000;
const MAX_TEXT = 200;

/**
 * Reads rules that came from outside. Unknown fields are ignored and an unknown version is refused.
 * Any broken rule refuses the whole answer: dropping it quietly would leave a site open.
 */
export function readRuleSet(value: unknown): RuleSetResult {
  if (!isObject(value)) return { problem: "badAnswer" };
  if (value.version !== 1) return { problem: typeof value.version === "number" ? "newerVersion" : "badAnswer" };
  try {
    return {
      ruleSet: {
        version: 1,
        dayStartMinute: minuteOfDay(value.dayStartMinute),
        paused: value.paused === true,
        sections: SECTION_IDS.filter((id) => list(value.sections ?? [], MAX_TEXT).includes(id)),
        rules: readRules(value.rules),
      },
    };
  } catch {
    return { problem: "badAnswer" };
  }
}

function readRules(value: unknown): Rule[] {
  const rules = list(value, MAX_RULES).map(readRule);
  if (new Set(rules.map(({ id }) => id)).size !== rules.length) throw new TypeError("two rules with one id");
  if (rules.flatMap(({ sites }) => sites).length > MAX_ALL_SITES) throw new TypeError("too many sites");
  return rules;
}

function readRule(value: unknown): Rule {
  if (!isObject(value)) throw new TypeError("rule");
  const limit = value.limit == null ? undefined : readLimit(value.limit);
  const blockedHours = value.blockedHours == null ? undefined : list(value.blockedHours, MAX_HOURS).map(readHours);
  if (!limit && !blockedHours) throw new TypeError("a rule needs a limit or blocked hours");
  return {
    id: text(value.id),
    name: text(value.name),
    enabled: value.enabled !== false,
    sites: [...new Set(list(value.sites ?? [], MAX_SITES).map(readSite))],
    ...(limit && { limit }),
    ...(blockedHours && { blockedHours }),
  };
}

function readSite(value: unknown): string {
  const result = parseSite(text(value));
  if ("problem" in result) throw new TypeError("site");
  return result.site;
}

function readLimit(value: unknown): DailyLimit {
  if (!isObject(value)) throw new TypeError("limit");
  const typed = value.byDay ?? {};
  if (!isObject(typed)) throw new TypeError("byDay");
  const byDay = Object.entries(typed).map(
    ([day, minutes]) => [weekday(day), wholeNumber(minutes, DAY_MINUTES)] as const,
  );
  return {
    minutes: wholeNumber(value.minutes, DAY_MINUTES),
    shared: value.shared !== false,
    ...(byDay.length > 0 && { byDay: Object.fromEntries(byDay) }),
  };
}

function readHours(value: unknown): BlockedHours {
  if (!isObject(value)) throw new TypeError("hours");
  return {
    days: [...new Set(list(value.days, WEEKDAYS.length).map(weekday))],
    startMinute: minuteOfDay(value.startMinute),
    endMinute: minuteOfDay(value.endMinute),
  };
}

function weekday(value: unknown): Weekday {
  const day = WEEKDAYS.find((name) => name === value);
  if (!day) throw new TypeError("weekday");
  return day;
}

const minuteOfDay = (value: unknown) => wholeNumber(value, DAY_MINUTES - 1);

function wholeNumber(value: unknown, max: number): number {
  if (typeof value !== "number" || !Number.isInteger(value) || value < 0 || value > max) throw new TypeError("number");
  return value;
}

function text(value: unknown): string {
  if (typeof value !== "string" || value.length > MAX_TEXT) throw new TypeError("text");
  return value;
}

function list(value: unknown, max: number): unknown[] {
  if (!Array.isArray(value) || value.length > max) throw new TypeError("list");
  return value;
}

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
