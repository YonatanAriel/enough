import { ReportProblem } from "../reports/report.ts";
import { isCalendarDate, type CalendarDate } from "../time/calendarDate.ts";

/** The arguments of a tool call. Problems are worded so that an assistant can correct itself. */
export class ToolArguments {
  private readonly values: Record<string, unknown>;

  constructor(values: unknown, known: string[]) {
    if (values !== undefined && (typeof values !== "object" || values === null || Array.isArray(values))) {
      throw new ReportProblem("The arguments must be an object.");
    }
    this.values = (values ?? {}) as Record<string, unknown>;
    if (Object.keys(this.values).some((name) => !known.includes(name))) {
      throw new ReportProblem(known.length === 0 ? "This tool takes no arguments." : `Use only: ${known.join(", ")}.`);
    }
  }

  date(name: string): CalendarDate | undefined {
    const value = this.text(name);
    if (value !== undefined && !isCalendarDate(value)) {
      throw new ReportProblem(`'${name}' must be a date such as 2026-12-30.`);
    }
    return value;
  }

  choice<T extends string>(name: string, choices: readonly T[], fallback: T): T {
    const value = this.text(name);
    if (value === undefined) return fallback;
    const choice = choices.find((candidate) => candidate === value);
    if (choice === undefined) throw new ReportProblem(`'${name}' must be one of ${choices.join(", ")}.`);
    return choice;
  }

  text(name: string): string | undefined {
    const value = this.values[name];
    if (value === undefined || value === null) return undefined;
    if (typeof value !== "string" || value.length > 300) throw new ReportProblem(`'${name}' must be a short text.`);
    return value;
  }
}
