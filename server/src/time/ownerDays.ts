import type { DayStartChange } from "../rules/ruleSet.ts";
import { addDays, dateOf, wallClockMidnight, type CalendarDate } from "./calendarDate.ts";
import type { TimeZone } from "./timeZone.ts";

const HALF_DAY_SECONDS = 12 * 60 * 60;

/** One of the owner's days in Unix seconds, from [start] up to but not including [end]. */
export interface DayWindow {
  /** The date on which the day started. */
  date: CalendarDate;
  start: number;
  end: number;
}

/** Cuts time into the owner's days, which start at an hour of their choice. Follows DayStart.kt. */
export class OwnerDays {
  readonly zone: TimeZone;
  private readonly startMinute: number;
  private readonly change: DayStartChange | undefined;

  constructor(zone: TimeZone, startMinute: number, change?: DayStartChange) {
    this.zone = zone;
    this.startMinute = startMinute;
    this.change = change;
  }

  dayAt(moment: number): DayWindow {
    if (this.change === undefined) return this.regularDay(moment, this.startMinute);

    const { previousMinute, todayEndsAt: oldEnd } = this.change;
    const firstNewStart = this.regularDay(oldEnd - 1, this.startMinute).end;
    if (moment >= firstNewStart) return this.regularDay(moment, this.startMinute);
    if (firstNewStart - oldEnd < HALF_DAY_SECONDS && moment >= this.regularDay(oldEnd - 1, previousMinute).start) {
      return { ...this.regularDay(oldEnd - 1, previousMinute), end: firstNewStart };
    }
    if (moment >= oldEnd) return this.dayFrom(oldEnd, firstNewStart);
    return this.regularDay(moment, previousMinute);
  }

  /** The days that started on the dates [from] to [to], oldest first. */
  between(from: CalendarDate, to: CalendarDate): DayWindow[] {
    const days: DayWindow[] = [];
    let day = this.dayAt(this.zone.momentOf(wallClockMidnight(from)));
    while (day.date <= to) {
      if (day.date >= from) days.push(day);
      day = this.dayAt(day.end);
    }
    return days;
  }

  private regularDay(moment: number, minute: number): DayWindow {
    const today = dateOf(this.zone.wallClockAt(moment));
    const startToday = this.startOn(today, minute);
    if (startToday <= moment) return { date: today, start: startToday, end: this.startOn(addDays(today, 1), minute) };
    const yesterday = addDays(today, -1);
    return { date: yesterday, start: this.startOn(yesterday, minute), end: startToday };
  }

  private startOn(date: CalendarDate, minute: number): number {
    return this.zone.momentOf(wallClockMidnight(date) + minute * 60);
  }

  private dayFrom(start: number, end: number): DayWindow {
    return { date: dateOf(this.zone.wallClockAt(start)), start, end };
  }
}
