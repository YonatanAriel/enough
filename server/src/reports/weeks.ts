import { addDays, type CalendarDate } from "../time/calendarDate.ts";
import { dayTotals } from "./dayTotals.ts";
import { spoken, toMinutes } from "./duration.ts";
import { periodOf, type Period } from "./period.ts";
import { ReportProblem, type Report, type Source } from "./report.ts";
import { targetTimes, totalSeconds, type TargetTime } from "./targetTimes.ts";

const WEEK = 7;
const MAX_CHANGES = 10;

/** Seven full days against the seven before them, so a running day never makes a week look better. */
export async function weeksReport(source: Source, lastDay?: CalendarDate): Promise<Report> {
  const to = lastDay ?? addDays(source.today.date, -1);
  if (to >= source.today.date) throw new ReportProblem("'to' must be a day that is over.");
  const [week, before] = await Promise.all([summarise(source, to), summarise(source, addDays(to, -WEEK))]);
  const percent = before.seconds === 0 ? null : Math.round((week.seconds / before.seconds - 1) * 100);
  return {
    text: `${describe(week)} The seven days before: ${describe(before)} ${describeChange(percent)}`,
    data: { week: numbers(week), before: numbers(before), changePercent: percent, changes: changes(week, before) },
  };
}

interface Week {
  period: Period;
  times: TargetTime[];
  seconds: number;
  unlocks: number;
  blocks: number;
  daysWithUse: number;
}

async function summarise(source: Source, to: CalendarDate): Promise<Week> {
  const period = periodOf(source, addDays(to, 1 - WEEK), to);
  const [times, totals] = await Promise.all([
    targetTimes(source.db, period.span),
    dayTotals(source.db, period.days, null),
  ]);
  return {
    period,
    times,
    seconds: totalSeconds(times),
    unlocks: totals.reduce((sum, { unlocks }) => sum + unlocks, 0),
    blocks: totals.reduce((sum, { blocks }) => sum + blocks, 0),
    daysWithUse: totals.filter(({ seconds }) => seconds > 0).length,
  };
}

function numbers({ period, seconds, unlocks, blocks, daysWithUse }: Week) {
  return { from: period.from, to: period.to, totalMinutes: toMinutes(seconds), unlocks, blocks, daysWithUse };
}

function describe({ period, seconds, unlocks, daysWithUse }: Week): string {
  const gaps = daysWithUse < WEEK ? `, use on only ${daysWithUse} of 7 days` : "";
  return `${period.from} to ${period.to}: ${spoken(seconds)} in apps, ${unlocks} unlocks${gaps}.`;
}

function describeChange(percent: number | null): string {
  if (percent === null) return "There is nothing to compare with.";
  if (percent === 0) return "About the same.";
  return `${Math.abs(percent)}% ${percent < 0 ? "less" : "more"} time.`;
}

/** The targets whose time changed most, in either direction. */
function changes(week: Week, before: Week) {
  const earlier = new Map(before.times.map((time) => [time.target, time]));
  const later = new Map(week.times.map((time) => [time.target, time]));
  return [...new Map([...earlier, ...later]).values()]
    .map(({ target, name }) => {
      const [now = 0, then = 0] = [later.get(target)?.seconds, earlier.get(target)?.seconds];
      return { target, name, minutes: toMinutes(now), minutesBefore: toMinutes(then), change: toMinutes(now - then) };
    })
    .filter(({ change }) => change !== 0)
    .sort((a, b) => Math.abs(b.change) - Math.abs(a.change))
    .slice(0, MAX_CHANGES);
}
