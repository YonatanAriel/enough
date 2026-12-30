const DAY_SECONDS = 24 * 60 * 60;

export function isTimeZone(name: string): boolean {
  try {
    new Intl.DateTimeFormat("en", { timeZone: name });
    return true;
  } catch {
    return false;
  }
}

/**
 * Converts between Unix seconds and a wall clock. Asking the runtime for an offset is slow, so it is asked once per
 * day, and more often only on a day on which the offset changes.
 */
export class TimeZone {
  readonly name: string;
  private readonly format: Intl.DateTimeFormat;
  private readonly offsetsByDay = new Map<number, number>();

  constructor(name: string) {
    this.name = name;
    this.format = new Intl.DateTimeFormat("en-US", {
      timeZone: name,
      hourCycle: "h23",
      year: "numeric",
      month: "numeric",
      day: "numeric",
      hour: "numeric",
      minute: "numeric",
      second: "numeric",
    });
  }

  /** Seconds that the wall clock is ahead of UTC at [moment]. */
  offsetAt(moment: number): number {
    const day = Math.floor(moment / DAY_SECONDS);
    const offset = this.offsetAtStartOf(day);
    return offset === this.offsetAtStartOf(day + 1) ? offset : this.readOffset(moment);
  }

  private offsetAtStartOf(day: number): number {
    const known = this.offsetsByDay.get(day);
    if (known !== undefined) return known;
    const offset = this.readOffset(day * DAY_SECONDS);
    this.offsetsByDay.set(day, offset);
    return offset;
  }

  private readOffset(moment: number): number {
    const parts: Record<string, number> = {};
    for (const { type, value } of this.format.formatToParts(moment * 1000)) parts[type] = Number(value);
    const { year = 0, month = 1, day = 1, hour = 0, minute = 0, second = 0 } = parts;
    return Date.UTC(year, month - 1, day, hour, minute, second) / 1000 - moment;
  }

  /** The wall clock at [moment], written as if it were UTC. */
  wallClockAt(moment: number): number {
    return moment + this.offsetAt(moment);
  }

  /**
   * The moment at which the clock shows [wallClock]. As in java.time, a time that the clock skips moves on by the
   * length of the gap, and of a time that comes twice the first is taken.
   */
  momentOf(wallClock: number): number {
    const before = wallClock - this.offsetAt(wallClock - DAY_SECONDS);
    if (this.wallClockAt(before) === wallClock) return before;
    const after = wallClock - this.offsetAt(wallClock + DAY_SECONDS);
    return this.wallClockAt(after) === wallClock ? after : before;
  }

  /** Such as `2026-12-30T07:15:00+02:00`. */
  toIso(moment: number): string {
    const offset = this.offsetAt(moment);
    const minutes = Math.abs(offset) / 60;
    const hhmm = `${pad(Math.floor(minutes / 60))}:${pad(Math.floor(minutes % 60))}`;
    return `${new Date((moment + offset) * 1000).toISOString().slice(0, 19)}${offset < 0 ? "-" : "+"}${hhmm}`;
  }
}

function pad(value: number): string {
  return String(value).padStart(2, "0");
}
