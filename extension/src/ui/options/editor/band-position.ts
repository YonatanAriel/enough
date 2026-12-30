import { DAY_MINUTES } from "../../../core/time";
import type { BlockedHours } from "../../../core/types";

const STEP = 15;

/** Where a time of day sits on a band that begins at the owner's own day start. */
export const partOf = (minute: number, dayStartMinute: number): number =>
  ((minute - dayStartMinute + DAY_MINUTES) % DAY_MINUTES) / DAY_MINUTES;

/** The time of day under the pointer, in steps of a quarter hour. */
export function minuteAt(part: number, dayStartMinute: number): number {
  const steps = Math.round((Math.min(1, Math.max(0, part)) * DAY_MINUTES) / STEP);
  return (steps * STEP + dayStartMinute) % DAY_MINUTES;
}

/** One part, or two when the hours run over the end of the band. */
export function bandParts({ startMinute, endMinute }: BlockedHours, dayStartMinute: number): { from: number; to: number }[] {
  const from = partOf(startMinute, dayStartMinute);
  const to = partOf(endMinute, dayStartMinute);
  if (from < to) return [{ from, to }];
  return [{ from, to: 1 }, ...(to > 0 ? [{ from: 0, to }] : [])];
}
