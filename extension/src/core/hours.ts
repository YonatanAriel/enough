import { localMoment, weekdayOf, type Span } from "./time";
import type { BlockedHours } from "./types";

/** Every blocked stretch that starts between yesterday and a week from now, earliest first. */
export function spansAround(hours: BlockedHours[], now: number): Span[] {
  const spans: Span[] = [];
  for (let offset = -1; offset <= 8; offset++) {
    // Noon is always inside its own date, even on a daylight-saving day.
    const weekday = weekdayOf(localMoment(now, offset, 12 * 60));
    for (const block of hours) {
      if (!block.days.includes(weekday)) continue;
      const nextMorning = block.endMinute <= block.startMinute;
      spans.push({
        start: localMoment(now, offset, block.startMinute),
        end: localMoment(now, offset + (nextMorning ? 1 : 0), block.endMinute),
      });
    }
  }
  return spans.sort((a, b) => a.start - b.start);
}

/** When the blocked stretch that covers `now` ends, or null when none does. */
export function hoursEnd(hours: BlockedHours[], now: number): number | null {
  const ends = spansAround(hours, now)
    .filter((span) => span.start <= now && now < span.end)
    .map((span) => span.end);
  return ends.length ? Math.max(...ends) : null;
}

export function nextHoursStart(hours: BlockedHours[], now: number): number | null {
  return spansAround(hours, now).find((span) => span.start > now)?.start ?? null;
}
