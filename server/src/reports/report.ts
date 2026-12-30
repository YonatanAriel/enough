import type { Phone } from "../history/phone.ts";
import type { DayWindow, OwnerDays } from "../time/ownerDays.ts";

/** An answer in two forms: a short text to read and the numbers behind it. */
export interface Report {
  text: string;
  data: Record<string, unknown>;
}

/** Everything a report is made from. */
export interface Source {
  db: D1Database;
  phone: Phone;
  days: OwnerDays;
  today: DayWindow;
  /** Unix seconds. */
  now: number;
}

/** A question that can't be answered as asked. The text is meant to be read. */
export class ReportProblem extends Error {}
