const DAY_SECONDS = 24 * 60 * 60;
const SHAPE = /^\d{4}-\d{2}-\d{2}$/;

/** A date on the owner's calendar, such as `2026-12-30`. Plain text, so dates sort and compare as they are. */
export type CalendarDate = string;

export function isCalendarDate(value: string): boolean {
  return SHAPE.test(value) && dateOf(wallClockMidnight(value)) === value;
}

/** Midnight of [date] on a wall clock written as if it were UTC. NaN for a date that can't be read. */
export function wallClockMidnight(date: CalendarDate): number {
  return Date.parse(`${date}T00:00:00Z`) / 1000;
}

export function dateOf(wallClock: number): CalendarDate {
  return Number.isNaN(wallClock) ? "" : new Date(wallClock * 1000).toISOString().slice(0, 10);
}

export function addDays(date: CalendarDate, days: number): CalendarDate {
  return dateOf(wallClockMidnight(date) + days * DAY_SECONDS);
}

/** How many dates there are from [from] to [to], both included. */
export function countDays(from: CalendarDate, to: CalendarDate): number {
  return (wallClockMidnight(to) - wallClockMidnight(from)) / DAY_SECONDS + 1;
}
