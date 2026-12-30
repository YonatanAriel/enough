import { BUCKET_SECONDS, bucketAt } from "../time/bucket.ts";
import type { DayWindow } from "../time/ownerDays.ts";
import type { TimeZone } from "../time/timeZone.ts";

const HOUR_SECONDS = 60 * 60;

/** Seconds of use in each hour of the clock, 0 to 23, added up over [days]. */
export async function hourTotals(
  db: D1Database,
  zone: TimeZone,
  days: DayWindow[],
  target: string | null,
): Promise<number[]> {
  const [first, last] = [days[0], days.at(-1)];
  const hours = new Array<number>(24).fill(0);
  if (first === undefined || last === undefined) return hours;

  const { results } = await db
    .prepare(TIME_PER_BUCKET)
    .bind(bucketAt(first.start), bucketAt(last.end), target)
    .all<{ bucket: number; seconds: number }>();
  for (const { bucket, seconds } of results) {
    const moment = bucket * BUCKET_SECONDS;
    const hour = Math.floor(zone.wallClockAt(moment) / HOUR_SECONDS) % 24;
    hours[hour] = (hours[hour] ?? 0) + seconds;
  }
  return hours;
}

const TIME_PER_BUCKET = `
  SELECT bucket, sum(seconds) AS seconds
  FROM usage
  WHERE bucket >= ?1 AND bucket < ?2
    AND CASE WHEN ?3 IS NULL THEN substr(target, 1, 4) = 'app:' ELSE target = ?3 END
  GROUP BY bucket
  ORDER BY bucket`;
