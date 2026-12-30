import { WEEKDAYS } from "../core/types";
import { weekdayOf } from "../core/time";
import type { Messages } from "./index";

const twoDigits = (value: number) => String(value).padStart(2, "0");

export const clockOfMinute = (minute: number) => `${twoDigits(Math.floor(minute / 60))}:${twoDigits(minute % 60)}`;

export function clockOf(moment: number): string {
  const date = new Date(moment);
  return clockOfMinute(date.getHours() * 60 + date.getMinutes());
}

export function minuteOfClock(clock: string): number | null {
  const [, hours, minutes] = /^(\d{2}):(\d{2})/.exec(clock) ?? [];
  return hours && minutes ? Number(hours) * 60 + Number(minutes) : null;
}

/** "07:00", or "Monday at 07:00" when that hour comes round more than once before then. */
export function momentText(moment: number, now: number, messages: Messages): string {
  const time = clockOf(moment);
  if (moment - now < 24 * 3_600_000) return time;
  return messages.dayAndTime(messages.weekdays[WEEKDAYS.indexOf(weekdayOf(moment))]!, time);
}

/** Rounded up, so "1 min" stays until the time is really over. */
export function durationText(seconds: number, messages: Messages): string {
  const total = Math.max(0, Math.ceil(seconds / 60));
  return messages.shortDuration(Math.floor(total / 60), total % 60);
}
