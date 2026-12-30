import { WEEKDAYS, type Weekday } from "./types";

export const MINUTE = 60_000;
export const HOUR = 60 * MINUTE;
export const DAY_MINUTES = 24 * 60;

export interface Span {
  start: number;
  end: number;
}

/**
 * A wall-clock moment, counted in days from the date of `now`.
 * Going through Date (and never adding 24 hours) keeps daylight-saving days right.
 */
export function localMoment(now: number, dayOffset: number, minute: number): number {
  const date = new Date(now);
  return new Date(date.getFullYear(), date.getMonth(), date.getDate() + dayOffset, 0, minute).getTime();
}

export function weekdayOf(moment: number): Weekday {
  return WEEKDAYS[new Date(moment).getDay()]!;
}

/** The owner's day that contains `now`: it runs from their own start hour, not from midnight. */
export function ownDay(now: number, dayStartMinute: number): Span {
  const today = localMoment(now, 0, dayStartMinute);
  const offset = now < today ? -1 : 0;
  return {
    start: localMoment(now, offset, dayStartMinute),
    end: localMoment(now, offset + 1, dayStartMinute),
  };
}
