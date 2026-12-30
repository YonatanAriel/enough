import { FORMAT_VERSION, SECTIONS, WEEKDAYS } from "../rules/ruleSet.ts";
import type { BlockedHours, DailyLimit, DayStartChange, Rule, RuleSet } from "../rules/ruleSet.ts";
import { asObject, field, flag, integer, listOf, maybe, nameOf, oneOf, refuse, setOf, text, type Parse } from "./fields.ts";
import { MAX_ITEMS, MAX_NAME_LENGTH, MAX_TIME, MINUTES_PER_DAY } from "./limits.ts";
import { host, packageName } from "./targets.ts";

/** Reads the shared rules format. Unknown fields are dropped, an unknown version is refused. */
export const parseRuleSet: Parse<RuleSet> = (value) => {
  const fields = asObject(value);
  const version = field(fields, "version", formatVersion);
  const updatedAt = maybe(fields, "updatedAt", timestamp);
  const dayStartChange = maybe(fields, "dayStartChange", parseDayStartChange);
  return {
    version,
    ...(updatedAt === undefined ? {} : { updatedAt }),
    dayStartMinute: maybe(fields, "dayStartMinute", minuteOfDay) ?? 0,
    ...(dayStartChange === undefined ? {} : { dayStartChange }),
    paused: maybe(fields, "paused", flag) ?? false,
    sections: maybe(fields, "sections", sections) ?? [],
    rules: maybe(fields, "rules", listOf(parseRule, MAX_ITEMS.rules)) ?? [],
  };
};

export const formatVersion: Parse<typeof FORMAT_VERSION> = (value) =>
  value === FORMAT_VERSION ? FORMAT_VERSION : refuse(`must be ${FORMAT_VERSION}`);

const minuteOfDay = integer(0, MINUTES_PER_DAY - 1);
const minutesPerDay = integer(0, MINUTES_PER_DAY);
const timestamp = text(40, /^[0-9T:.Z+-]+$/);
const sections = setOf(oneOf(SECTIONS), 50);
const weekday = oneOf(WEEKDAYS);
const weekdays = setOf(weekday, WEEKDAYS.length);
const apps = setOf(packageName, MAX_ITEMS.targetsPerRule);
const sites = setOf(host, MAX_ITEMS.targetsPerRule);
const ruleId = text(64, /^[A-Za-z0-9_-]+$/);
const ruleName = nameOf(MAX_NAME_LENGTH);

const parseRule: Parse<Rule> = (value) => {
  const fields = asObject(value);
  const limit = maybe(fields, "limit", parseLimit);
  return {
    id: field(fields, "id", ruleId),
    name: field(fields, "name", ruleName),
    enabled: maybe(fields, "enabled", flag) ?? true,
    apps: maybe(fields, "apps", apps) ?? [],
    sites: maybe(fields, "sites", sites) ?? [],
    includeCompanionSites: maybe(fields, "includeCompanionSites", flag) ?? true,
    ...(limit === undefined ? {} : { limit }),
    blockedHours: maybe(fields, "blockedHours", listOf(parseBlockedHours, MAX_ITEMS.blockedHoursPerRule)) ?? [],
  };
};

const parseLimit: Parse<DailyLimit> = (value) => {
  const fields = asObject(value);
  return {
    minutes: field(fields, "minutes", minutesPerDay),
    byDay: maybe(fields, "byDay", parseByDay) ?? {},
    shared: maybe(fields, "shared", flag) ?? true,
  };
};

const parseByDay: Parse<DailyLimit["byDay"]> = (value) => {
  const fields = asObject(value);
  return Object.fromEntries(Object.keys(fields).map((day) => [weekday(day), field(fields, day, minutesPerDay)]));
};

const parseBlockedHours: Parse<BlockedHours> = (value) => {
  const fields = asObject(value);
  return {
    days: field(fields, "days", weekdays),
    startMinute: field(fields, "startMinute", minuteOfDay),
    endMinute: field(fields, "endMinute", minuteOfDay),
  };
};

const parseDayStartChange: Parse<DayStartChange> = (value) => {
  const fields = asObject(value);
  return {
    previousMinute: field(fields, "previousMinute", minuteOfDay),
    todayEndsAt: field(fields, "todayEndsAt", integer(0, MAX_TIME)),
  };
};
