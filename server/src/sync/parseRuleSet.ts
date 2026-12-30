import { FORMAT_VERSION, SECTIONS, WEEKDAYS } from "../rules/ruleSet.ts";
import type { BlockedHours, DailyLimit, DayStartChange, Rule, RuleSet } from "../rules/ruleSet.ts";
import { allSitesOf } from "../rules/rulesForExtension.ts";
import { asObject, field, flag, integer, listOf, maybe, nameOf, oneOf, refuse, setOf, text, type Parse } from "./fields.ts";
import { MAX_NAME_LENGTH, MAX_TIME, MINUTES_PER_DAY, RULE_LIMITS } from "./limits.ts";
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
    rules: maybe(fields, "rules", parseRules) ?? [],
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
const apps = setOf(packageName, RULE_LIMITS.targetsPerRule);
const sites = setOf(host, RULE_LIMITS.targetsPerRule);
const ruleId = text(64, /^[A-Za-z0-9_-]+$/);
const ruleName = nameOf(MAX_NAME_LENGTH);

const parseRules: Parse<Rule[]> = (value) => {
  const rules = listOf(parseRule, RULE_LIMITS.rules)(value);
  const siteCount = rules.reduce((sum, rule) => sum + allSitesOf(rule).length, 0);
  return siteCount <= RULE_LIMITS.sites ? rules : refuse(`must have at most ${RULE_LIMITS.sites} sites together`);
};

const parseRule: Parse<Rule> = (value) => {
  const fields = asObject(value);
  const limit = maybe(fields, "limit", parseLimit);
  const rule: Rule = {
    id: field(fields, "id", ruleId),
    name: field(fields, "name", ruleName),
    enabled: maybe(fields, "enabled", flag) ?? true,
    apps: maybe(fields, "apps", apps) ?? [],
    sites: maybe(fields, "sites", sites) ?? [],
    includeCompanionSites: maybe(fields, "includeCompanionSites", flag) ?? true,
    ...(limit === undefined ? {} : { limit }),
    blockedHours: maybe(fields, "blockedHours", listOf(parseBlockedHours, RULE_LIMITS.blockedHoursPerRule)) ?? [],
  };
  if (allSitesOf(rule).length <= RULE_LIMITS.targetsPerRule) return rule;
  return refuse(`must have at most ${RULE_LIMITS.targetsPerRule} sites, with those of its apps`);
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
