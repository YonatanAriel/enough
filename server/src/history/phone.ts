import type { RuleSet } from "../rules/ruleSet.ts";
import type { GuardState, Health } from "../sync/sync.ts";
import { readableName } from "../text/readableName.ts";

/** What the phone last said about itself. */
export interface Phone {
  timeZone: string;
  rules: RuleSet | undefined;
  health: Health | undefined;
  /** Unix seconds. */
  syncedAt: number;
}

interface PhoneRow {
  time_zone: string;
  rules: string | null;
  guard: GuardState | null;
  guard_seen_at: number | null;
  synced_at: number;
}

/** Null until the phone has synced once. */
export async function loadPhone(db: D1Database): Promise<Phone | null> {
  const row = await db.prepare("SELECT * FROM phone WHERE id = 1").first<PhoneRow>();
  if (row === null) return null;
  const { guard, guard_seen_at: lastSeen } = row;
  return {
    timeZone: row.time_zone,
    rules: row.rules === null ? undefined : withReadableNames(JSON.parse(row.rules) as RuleSet),
    health: guard === null || lastSeen === null ? undefined : { guard, lastSeen },
    syncedAt: row.synced_at,
  };
}

/** Cleans the names again, because an older version may have saved them with something hidden in them. */
function withReadableNames(ruleSet: RuleSet): RuleSet {
  const clean = (name: string) => readableName(name, name.length);
  return { ...ruleSet, rules: ruleSet.rules.map((rule) => ({ ...rule, name: clean(rule.name) })) };
}
