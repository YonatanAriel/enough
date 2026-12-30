import { blocksReport } from "../reports/blocks.ts";
import { healthReport } from "../reports/health.ts";
import { periodOf } from "../reports/period.ts";
import type { Report, Source } from "../reports/report.ts";
import { rulesReport } from "../reports/rules.ts";
import { todayReport } from "../reports/today.ts";
import { GROUPINGS, usageReport } from "../reports/usage.ts";
import { weeksReport } from "../reports/weeks.ts";
import type { ToolArguments } from "./arguments.ts";

/** One question an assistant may ask. There is no tool that changes anything. */
export interface Tool {
  name: string;
  title: string;
  description: string;
  properties: Record<string, object>;
  run(source: Source, args: ToolArguments): Report | Promise<Report>;
}

const FROM = { type: "string", format: "date", description: "First day, such as 2026-12-24. Default: 7 days in all." };
const TO = { type: "string", format: "date", description: "Last day, included. Default: today." };

export const TOOLS: Tool[] = [
  {
    name: "get_today",
    title: "Today's screen time",
    description:
      "Phone use so far today: time in all apps, per app, website and section, unlocks and blocks. " +
      "The owner's day can start at another hour than midnight. Websites are part of their browser's time.",
    properties: {},
    run: todayReport,
  },
  {
    name: "get_usage",
    title: "Screen time over a period",
    description:
      "Phone use from one day to another, at most 92 days. Group by day for a trend, by hour for the times of day, " +
      "or by target for apps, websites and sections.",
    properties: {
      from: FROM,
      to: TO,
      groupBy: { type: "string", enum: GROUPINGS, description: "Default: day." },
      target: {
        type: "string",
        description: "Only for day and hour: one target as other tools name it, such as app:com.example.",
      },
    },
    run: (source, args) =>
      usageReport(
        source,
        periodOf(source, args.date("from"), args.date("to")),
        args.choice("groupBy", GROUPINGS, "day"),
        args.text("target") ?? null,
      ),
  },
  {
    name: "compare_weeks",
    title: "Compare two weeks",
    description:
      "Seven full days against the seven days before them: totals, unlocks, blocks and what changed most. " +
      "Check daysWithUse before drawing conclusions, because history may have gaps.",
    properties: {
      to: { ...TO, description: "Last day of the later week. Default: yesterday." },
    },
    run: (source, args) => weeksReport(source, args.date("to")),
  },
  {
    name: "get_rules",
    title: "Blocking rules",
    description:
      "The limits, blocked hours and switched-off sections the owner chose. They can only be changed on the phone. " +
      "Minutes such as startMinute count from midnight.",
    properties: {},
    run: rulesReport,
  },
  {
    name: "get_blocks",
    title: "Blocked attempts",
    description: "How often apps, websites and sections were blocked over a period, and the latest 50 times.",
    properties: { from: FROM, to: TO },
    run: (source, args) => blocksReport(source, periodOf(source, args.date("from"), args.date("to"))),
  },
  {
    name: "get_health",
    title: "Is blocking working?",
    description: "Whether blocking runs on the phone, and when the phone last sent anything.",
    properties: {},
    run: healthReport,
  },
];

/** The tool list as the protocol wants it. */
export const TOOL_LIST = TOOLS.map(({ name, title, description, properties }) => ({
  name,
  title,
  description,
  inputSchema: { type: "object", properties, additionalProperties: false },
  annotations: { title, readOnlyHint: true, destructiveHint: false, idempotentHint: true, openWorldHint: false },
}));
