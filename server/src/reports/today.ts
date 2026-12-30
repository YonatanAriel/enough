import { spoken, toMinutes } from "./duration.ts";
import { dayTotals } from "./dayTotals.ts";
import type { Report, Source } from "./report.ts";
import { describeTop, listByKind, targetTimes, totalSeconds } from "./targetTimes.ts";

export async function todayReport({ db, days, today, now }: Source): Promise<Report> {
  const [times, totals] = await Promise.all([targetTimes(db, today), dayTotals(db, [today], null)]);
  const total = totalSeconds(times);
  const { unlocks = 0, blocks = 0 } = totals[0] ?? {};
  const top = describeTop(times, "apps");
  return {
    text:
      `Today (${today.date}, since ${days.zone.toIso(today.start).slice(11, 16)}): ${spoken(total)} in apps, ` +
      `${unlocks} unlocks, ${blocks} blocks.${top === "" ? "" : ` Most: ${top}.`}`,
    data: {
      date: today.date,
      startedAt: days.zone.toIso(today.start),
      endsAt: days.zone.toIso(today.end),
      now: days.zone.toIso(now),
      totalMinutes: toMinutes(total),
      unlocks,
      blocks,
      ...listByKind(times),
    },
  };
}
