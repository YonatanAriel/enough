import { parseSite } from "./sites";
import { DAY_MINUTES } from "./time";
import { SECTION_IDS, WEEKDAYS, type BlockedHours, type DailyLimit, type Rule, type RuleSet, type Weekday } from "./types";

export type RuleSetProblem = "newerVersion" | "badAnswer";
export type RuleSetResult = { ruleSet: RuleSet } | { problem: RuleSetProblem };

const MAX_RULES = 200;
const MAX_ITEMS = 500;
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
        sections: SECTION_IDS.filter((id) => list(value.sections ?? []).includes(id)),
        rules: list(value.rules, MAX_RULES).map(readRule),
      },
    };
  } catch {
    return { problem: "badAnswer" };
  }
}

function readRule(value: unknown): Rule {
  if (!isObject(value)) throw new TypeError("rule");
  const limit = value.limit == null ? undefined : readLimit(value.limit);
  const blockedHours = value.blockedHours == null ? undefined : list(value.blockedHours).map(readHours);
  if (!limit && !blockedHours) throw new TypeError("a rule needs a limit or blocked hours");
  return {
    id: text(value.id),
    name: text(value.name),
    enabled: value.enabled !== false,
    sites: [...new Set(list(value.sites ?? []).map(readSite))],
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
  const byDay = Object.entries(isObject(value.byDay) ? value.byDay : {}).map(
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
    days: [...new Set(list(value.days).map(weekday))],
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

function list(value: unknown, max = MAX_ITEMS): unknown[] {
  if (!Array.isArray(value) || value.length > max) throw new TypeError("list");
  return value;
}

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
