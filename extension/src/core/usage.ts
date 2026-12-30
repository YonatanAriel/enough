import type { Span } from "./time";
import type { Usage } from "./types";

/** Quarter hours: every time zone and every day start in 15-minute steps is a whole number of them. */
export const BUCKET = 15 * 60_000;

export function addUse(usage: Usage, sites: string[], span: Span): Usage {
  const next: Usage = { ...usage };
  for (let from = span.start; from < span.end; ) {
    const bucket = Math.floor(from / BUCKET);
    const to = Math.min(span.end, (bucket + 1) * BUCKET);
    const seconds = (to - from) / 1000;
    const row = { ...next[bucket] };
    for (const site of sites) row[site] = (row[site] ?? 0) + seconds;
    next[bucket] = row;
    from = to;
  }
  return next;
}

export function secondsUsed(usage: Usage, sites: string[], span: Span): number {
  let total = 0;
  for (const [bucket, row] of Object.entries(usage)) {
    const start = Number(bucket) * BUCKET;
    if (start < span.start || start >= span.end) continue;
    for (const site of sites) total += row[site] ?? 0;
  }
  return total;
}

/** Forgets everything that started before `oldest`. */
export function forgetBefore(usage: Usage, oldest: number): Usage {
  return Object.fromEntries(Object.entries(usage).filter(([bucket]) => Number(bucket) * BUCKET >= oldest));
}

export function oldestUse(usage: Usage): number | null {
  const buckets = Object.keys(usage).map(Number);
  return buckets.length > 0 ? Math.min(...buckets) * BUCKET : null;
}
