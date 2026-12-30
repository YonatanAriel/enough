import { spoken, toMinutes } from "./duration.ts";
import { dayTotals } from "./dayTotals.ts";
import { hourTotals } from "./hourTotals.ts";
import { quoted } from "../text/readableName.ts";
import type { Period } from "./period.ts";
import { ReportProblem, type Report, type Source } from "./report.ts";
import { describeTop, listByKind, targetTimes, totalSeconds } from "./targetTimes.ts";

export const GROUPINGS = ["day", "hour", "target"] as const;
export type Grouping = (typeof GROUPINGS)[number];

export async function usageReport(
  source: Source,
  period: Period,
  by: Grouping,
  target: string | null,
): Promise<Report> {
  if (by === "target" && target !== null) {
    throw new ReportProblem("'target' narrows the answer by day or by hour. Leave it out when grouping by target.");
  }
  const { from, to, complete } = period;
  const { text, data } = await REPORTS[by](source, period, target);
  const about = target === null ? "" : ` for ${quoted(target)}`;
  const note = complete ? "" : " The last day is still running.";
  return {
    text: `${from} to ${to}${about}: ${text}${note}`,
    data: { from, to, complete, groupBy: by, ...(target === null ? {} : { target }), ...data },
  };
}

const REPORTS: Record<Grouping, (source: Source, period: Period, target: string | null) => Promise<Report>> = {
  async day({ db }, { days }, target) {
    const totals = await dayTotals(db, days, target);
    const total = totals.reduce((sum, { seconds }) => sum + seconds, 0);
    return {
      text: `${spoken(total)} in all. ${totals.map(({ date, seconds }) => `${date} ${spoken(seconds)}`).join(", ")}.`,
      data: {
        totalMinutes: toMinutes(total),
        days: totals.map(({ seconds, ...day }) => ({ ...day, minutes: toMinutes(seconds) })),
      },
    };
  },

  async hour({ db, days: { zone } }, { days }, target) {
    const totals = await hourTotals(db, zone, days, target);
    const busiest = totals.indexOf(Math.max(...totals));
    const isUsed = totals.some((seconds) => seconds > 0);
    return {
      text: isUsed
        ? `the busiest hour starts at ${busiest}:00, on average ${spoken((totals[busiest] ?? 0) / days.length)} a day.`
        : "no use recorded.",
      data: {
        dayCount: days.length,
        hours: totals.map((seconds, hour) => ({
          hour,
          totalMinutes: toMinutes(seconds),
          minutesPerDay: toMinutes(seconds / days.length),
        })),
      },
    };
  },

  async target({ db }, { span }) {
    const times = await targetTimes(db, span);
    const [apps, sites] = [describeTop(times, "apps"), describeTop(times, "sites")];
    return {
      text: [`${spoken(totalSeconds(times))} in apps.`, apps && `Apps: ${apps}.`, sites && `Sites: ${sites}.`]
        .filter(Boolean)
        .join(" "),
      data: { totalMinutes: toMinutes(totalSeconds(times)), ...listByKind(times) },
    };
  },
};
