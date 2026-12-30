import { WEEKDAYS } from "../core/types";
import { HOUR, weekdayOf } from "../core/time";
import type { Messages } from "./index";

const twoDigits = (value: number) => String(value).padStart(2, "0");

export const clockOfMinute = (minute: number) => `${twoDigits(Math.floor(minute / 60))}:${twoDigits(minute % 60)}`;

export function clockOf(moment: number): string {
  const date = new Date(moment);
  return clockOfMinute(date.getHours() * 60 + date.getMinutes());
}

/** Reads "7", "07", "730", "7:30" and "07.30". null when it isn't a time of day. */
export function readClock(text: string): number | null {
  const [, hours, minutes = "0"] = /^(\d{1,2})(?:[:.]?(\d{2}))?$/.exec(text.trim()) ?? [];
  if (hours === undefined || Number(hours) > 23 || Number(minutes) > 59) return null;
  return Number(hours) * 60 + Number(minutes);
}

/** "07:00", or "Monday at 07:00" when that hour comes round more than once before then. */
export function momentText(moment: number, now: number, messages: Messages): string {
  const day = dayText(moment, now, messages);
  return day ? messages.dayAndTime(day, clockOf(moment)) : clockOf(moment);
}

/** The weekday, or null within the next 24 hours, when the time alone is clear. */
export function dayText(moment: number, now: number, messages: Messages): string | null {
  return moment - now < 24 * HOUR ? null : messages.weekdays[WEEKDAYS.indexOf(weekdayOf(moment))]!;
}

/** A moment that has passed: the time alone today, with the date before that. */
export function pastText(moment: number, now: number, messages: Messages): string {
  const sameDay = new Date(moment).toDateString() === new Date(now).toDateString();
  const date = new Intl.DateTimeFormat(messages.locale, { day: "numeric", month: "long" }).format(moment);
  return sameDay ? clockOf(moment) : `${date}, ${clockOf(moment)}`;
}

/** Rounded up, so "1 min" stays until the time is really over. */
export function durationText(seconds: number, messages: Messages): string {
  const total = Math.max(0, Math.ceil(seconds / 60));
  return messages.shortDuration(Math.floor(total / 60), total % 60);
}
