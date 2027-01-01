import { MINUTE, ownDay, type Span } from "./time";
import type { Usage } from "./types";

export const QUARTER = 15 * MINUTE;

/** Use is kept in quarter hours. The one in which the owner's day starts is cut in two, so each day has its own part. */
export function pieceAt(moment: number, dayStartMinute: number): Span {
  const quarter = Math.floor(moment / QUARTER) * QUARTER;
  const day = ownDay(moment, dayStartMinute);
  return { start: Math.max(quarter, day.start), end: Math.min(quarter + QUARTER, day.end) };
}

const startOf = (key: string) => Number(key) * MINUTE;

export function addUse(usage: Usage, sites: string[], span: Span, dayStartMinute: number): Usage {
  const next: Usage = { ...usage };
  for (let from = span.start; from < span.end; ) {
    const piece = pieceAt(from, dayStartMinute);
    const to = Math.min(span.end, piece.end);
    const key = piece.start / MINUTE;
    const row = { ...next[key] };
    for (const site of sites) row[site] = (row[site] ?? 0) + (to - from) / 1000;
    next[key] = row;
    from = to;
  }
  return next;
}

export function secondsUsed(usage: Usage, sites: string[], span: Span): number {
  let total = 0;
  for (const { start, row } of piecesOf(usage)) {
    if (start < span.start || start >= span.end) continue;
    for (const site of sites) total += row[site] ?? 0;
  }
  return total;
}

export function piecesOf(usage: Usage): { start: number; row: Record<string, number> }[] {
  return Object.entries(usage).map(([key, row]) => ({ start: startOf(key), row }));
}

/** Forgets everything that started before `oldest`. */
export function forgetBefore(usage: Usage, oldest: number): Usage {
  return Object.fromEntries(Object.entries(usage).filter(([key]) => startOf(key) >= oldest));
}

export function oldestUse(usage: Usage): number | null {
  const starts = Object.keys(usage).map(startOf);
  return starts.length > 0 ? Math.min(...starts) : null;
}
