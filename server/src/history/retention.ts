import { bucketAt } from "../time/bucket.ts";

const DAY_SECONDS = 24 * 60 * 60;
const KEEP_DAYS = 400;

/** History before this moment is not kept. */
export function oldestKept(now: number): number {
  return now - KEEP_DAYS * DAY_SECONDS;
}

/** The nightly cleaning: old history with the names of its apps, and sign-in rows that can't be used any more. */
export async function cleanUp(db: D1Database, now: number): Promise<void> {
  const oldest = oldestKept(now);
  await db.batch([
    db.prepare("DELETE FROM usage WHERE bucket < ?").bind(bucketAt(oldest)),
    db.prepare("DELETE FROM unlocks WHERE bucket < ?").bind(bucketAt(oldest)),
    db.prepare("DELETE FROM blocks WHERE at < ?").bind(oldest),
    db.prepare(DELETE_UNUSED_NAMES),
    db.prepare("DELETE FROM codes WHERE expires_at <= ?").bind(now),
    db.prepare("DELETE FROM tokens WHERE expires_at <= ?").bind(now),
    db.prepare("DELETE FROM attempts WHERE window_ends_at <= ?").bind(now),
    db.prepare(`
      DELETE FROM grants
      WHERE NOT EXISTS (SELECT 1 FROM tokens WHERE grant_id = grants.id)
        AND NOT EXISTS (SELECT 1 FROM codes WHERE grant_id = grants.id)`),
  ]);
}

/** Reads the history once and collects its targets. Asking for each name by itself would read it once per name. */
const DELETE_UNUSED_NAMES = `
  DELETE FROM app_names
  WHERE 'app:' || package NOT IN (SELECT target FROM usage UNION ALL SELECT target FROM blocks)`;
