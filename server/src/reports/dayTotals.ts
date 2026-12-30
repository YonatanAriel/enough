import { bucketAt } from "../time/bucket.ts";
import type { DayWindow } from "../time/ownerDays.ts";

/** One day in three numbers. */
export interface DayTotal {
  date: string;
  seconds: number;
  unlocks: number;
  blocks: number;
}

/** Totals per day. With [target] the time is only that target's; otherwise it is the time in all apps. */
export async function dayTotals(db: D1Database, days: DayWindow[], target: string | null): Promise<DayTotal[]> {
  const spans = JSON.stringify(
    days.map(({ start, end }) => ({ start, end, from: bucketAt(start), to: bucketAt(end) })),
  );
  const [time, unlocks, blocks] = await db.batch<{ day: number; amount: number }>([
    db.prepare(TIME_PER_DAY).bind(spans, target),
    db.prepare(UNLOCKS_PER_DAY).bind(spans),
    db.prepare(BLOCKS_PER_DAY).bind(spans),
  ]);
  const byDay = (result: typeof time) => new Map(result?.results.map(({ day, amount }) => [day, amount]));
  const [seconds, unlockCounts, blockCounts] = [byDay(time), byDay(unlocks), byDay(blocks)];
  return days.map(({ date }, day) => ({
    date,
    seconds: seconds.get(day) ?? 0,
    unlocks: unlockCounts.get(day) ?? 0,
    blocks: blockCounts.get(day) ?? 0,
  }));
}

/** CROSS JOIN keeps the days on the outside, so each day is one short walk along the primary key. */
const TIME_PER_DAY = `
  SELECT days.key AS day, sum(seconds) AS amount
  FROM json_each(?1) AS days CROSS JOIN usage
  WHERE bucket >= days.value ->> 'from' AND bucket < days.value ->> 'to'
    AND CASE WHEN ?2 IS NULL THEN substr(target, 1, 4) = 'app:' ELSE target = ?2 END
  GROUP BY days.key`;

const UNLOCKS_PER_DAY = `
  SELECT days.key AS day, sum(count) AS amount
  FROM json_each(?1) AS days CROSS JOIN unlocks
  WHERE bucket >= days.value ->> 'from' AND bucket < days.value ->> 'to'
  GROUP BY days.key`;

const BLOCKS_PER_DAY = `
  SELECT days.key AS day, count(*) AS amount
  FROM json_each(?1) AS days CROSS JOIN blocks
  WHERE at >= days.value ->> 'start' AND at < days.value ->> 'end'
  GROUP BY days.key`;
