import type { Sync } from "../sync/sync.ts";

/**
 * Saves one sync in a single transaction. Every list travels as one JSON parameter, so the number of statements
 * stays the same however long the lists are, and nothing sent ever becomes part of the SQL text.
 */
export async function storeSync(db: D1Database, sync: Sync, now: number): Promise<void> {
  const statements = [phoneStatement(db, sync, now)];
  const lists: [string, unknown[]][] = [
    [SAVE_USAGE, sync.usage],
    [SAVE_UNLOCKS, sync.unlocks],
    [SAVE_BLOCKS, sync.blocks],
    [SAVE_APP_NAMES, sync.appNames],
  ];
  for (const [sql, rows] of lists) {
    if (rows.length > 0) statements.push(db.prepare(sql).bind(JSON.stringify(rows)));
  }
  await db.batch(statements);
}

function phoneStatement(db: D1Database, { timeZone, rules, health }: Sync, now: number): D1PreparedStatement {
  const savedRules = rules === undefined ? null : JSON.stringify(rules);
  return db.prepare(SAVE_PHONE).bind(timeZone, savedRules, health?.guard ?? null, health?.lastSeen ?? null, now);
}

const SAVE_PHONE = `
  INSERT INTO phone (id, time_zone, rules, guard, guard_seen_at, synced_at) VALUES (1, ?, ?, ?, ?, ?)
  ON CONFLICT (id) DO UPDATE SET
    time_zone = excluded.time_zone,
    rules = coalesce(excluded.rules, rules),
    guard = coalesce(excluded.guard, guard),
    guard_seen_at = coalesce(excluded.guard_seen_at, guard_seen_at),
    synced_at = excluded.synced_at`;

/** Rows that didn't change are not written again, because the free plan counts written rows. */
const SAVE_USAGE = `
  INSERT INTO usage (bucket, target, seconds)
  SELECT value ->> 'bucket', value ->> 'target', value ->> 'seconds' FROM json_each(?) WHERE true
  ON CONFLICT (bucket, target) DO UPDATE SET seconds = excluded.seconds WHERE seconds <> excluded.seconds`;

const SAVE_UNLOCKS = `
  INSERT INTO unlocks (bucket, count)
  SELECT value ->> 'bucket', value ->> 'count' FROM json_each(?) WHERE true
  ON CONFLICT (bucket) DO UPDATE SET count = excluded.count WHERE count <> excluded.count`;

const SAVE_BLOCKS = `
  INSERT INTO blocks (at, target, reason)
  SELECT value ->> 'at', value ->> 'target', value ->> 'reason' FROM json_each(?) WHERE true
  ON CONFLICT (at, target) DO NOTHING`;

const SAVE_APP_NAMES = `
  INSERT INTO app_names (package, label)
  SELECT value ->> 'package', value ->> 'label' FROM json_each(?) WHERE true
  ON CONFLICT (package) DO UPDATE SET label = excluded.label WHERE label <> excluded.label`;
