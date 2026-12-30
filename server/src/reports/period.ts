import { addDays, countDays, type CalendarDate } from "../time/calendarDate.ts";
import type { DayWindow } from "../time/ownerDays.ts";
import { ReportProblem, type Source } from "./report.ts";

const MAX_DAYS = 92;
const DEFAULT_DAYS = 7;

/** A stretch of the owner's days. */
export interface Period {
  from: CalendarDate;
  to: CalendarDate;
  days: DayWindow[];
  /** From the start of the first day to the end of the last. */
  span: { start: number; end: number };
  /** False while the last day is still running. */
  complete: boolean;
}

/** Without dates, the last seven days including today. */
export function periodOf(source: Source, wantedFrom?: CalendarDate, wantedTo?: CalendarDate): Period {
  const today = source.today.date;
  const to = wantedTo ?? today;
  const from = wantedFrom ?? addDays(to, 1 - DEFAULT_DAYS);
  if (from > to) throw new ReportProblem("'from' must not be later than 'to'.");
  if (to > today) throw new ReportProblem(`'to' is in the future. Today is ${today}.`);
  if (countDays(from, to) > MAX_DAYS) throw new ReportProblem(`A period can have at most ${MAX_DAYS} days.`);

  const days = source.days.between(from, to);
  const span = { start: days[0]?.start ?? 0, end: days.at(-1)?.end ?? 0 };
  return { from, to, days, span, complete: span.end <= source.now };
}
