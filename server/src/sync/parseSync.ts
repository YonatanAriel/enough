import { HttpError } from "../http/httpError.ts";
import { BUCKET_SECONDS } from "../time/bucket.ts";
import { isTimeZone } from "../time/timeZone.ts";
import { asObject, field, FieldProblem, integer, listOf, maybe, nameOf, oneOf, refuse, text, type Parse } from "./fields.ts";
import { MAX_ITEMS, MAX_NAME_LENGTH, MAX_TIME } from "./limits.ts";
import { formatVersion, parseRuleSet } from "./parseRuleSet.ts";
import { BLOCK_REASONS, GUARD_STATES } from "./sync.ts";
import type { AppName, BlockRow, Health, Sync, UnlockRow, UsageRow } from "./sync.ts";
import { packageName, target } from "./targets.ts";

/** Checks everything before anything is saved. */
export function parseSync(body: unknown): Sync {
  try {
    const fields = asObject(body);
    field(fields, "version", formatVersion);
    return {
      timeZone: field(fields, "timeZone", timeZone),
      rules: maybe(fields, "rules", parseRuleSet),
      health: maybe(fields, "health", parseHealth),
      usage: maybe(fields, "usage", listOf(parseUsage, MAX_ITEMS.usage)) ?? [],
      unlocks: maybe(fields, "unlocks", listOf(parseUnlocks, MAX_ITEMS.unlocks)) ?? [],
      blocks: maybe(fields, "blocks", listOf(parseBlock, MAX_ITEMS.blocks)) ?? [],
      appNames: maybe(fields, "appNames", parseAppNames) ?? [],
    };
  } catch (error) {
    throw error instanceof FieldProblem ? new HttpError(400, "invalid_body", error.describe()) : error;
  }
}

const time = integer(0, MAX_TIME);
const bucket = integer(0, Math.floor(MAX_TIME / BUCKET_SECONDS));
const seconds = integer(0, BUCKET_SECONDS);
const unlockCount = integer(0, 10_000);
const reason = oneOf(BLOCK_REASONS);
const guardState = oneOf(GUARD_STATES);
const zoneName = text(64, /^[A-Za-z0-9_+/-]+$/);
const label = nameOf(MAX_NAME_LENGTH);

const timeZone: Parse<string> = (value) => {
  const name = zoneName(value);
  return isTimeZone(name) ? name : refuse("is not a known time zone");
};

const parseHealth: Parse<Health> = (value) => {
  const fields = asObject(value);
  return { guard: field(fields, "guard", guardState), lastSeen: field(fields, "lastSeen", time) };
};

const parseUsage: Parse<UsageRow> = (value) => {
  const fields = asObject(value);
  return {
    bucket: field(fields, "bucket", bucket),
    target: field(fields, "target", target),
    seconds: field(fields, "seconds", seconds),
  };
};

const parseUnlocks: Parse<UnlockRow> = (value) => {
  const fields = asObject(value);
  return { bucket: field(fields, "bucket", bucket), count: field(fields, "count", unlockCount) };
};

const parseBlock: Parse<BlockRow> = (value) => {
  const fields = asObject(value);
  return {
    at: field(fields, "at", time),
    target: field(fields, "target", target),
    reason: field(fields, "reason", reason),
  };
};

/** The problem doesn't name the app, because a package name says something about the owner. */
const parseAppNames: Parse<AppName[]> = (value) => {
  const entries = Object.entries(asObject(value));
  return listOf(parseAppName, MAX_ITEMS.appNames)(entries);
};

const parseAppName: Parse<AppName> = (entry) => {
  const [name, shown] = entry as [string, unknown];
  return { package: packageName(name), label: label(shown) };
};
