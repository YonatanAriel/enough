import { ReportProblem } from "../reports/report.ts";
import { openSource } from "../reports/source.ts";
import { ToolArguments } from "./arguments.ts";
import type { Tool } from "./tools.ts";

interface ToolResult {
  content: { type: "text"; text: string }[];
  structuredContent?: Record<string, unknown>;
  isError: boolean;
  [field: string]: unknown;
}

/** Runs a tool. A question that can't be answered comes back as text the assistant can act on. */
export async function callTool(tool: Tool, args: unknown, db: D1Database, now: number): Promise<ToolResult> {
  try {
    const known = new ToolArguments(args, Object.keys(tool.properties));
    const source = await openSource(db, now);
    const { text, data } = await tool.run(source, known);
    const lastSync = source.days.zone.toIso(source.phone.syncedAt);
    return {
      content: [{ type: "text", text }],
      structuredContent: { ...data, timeZone: source.phone.timeZone, lastSync },
      isError: false,
    };
  } catch (error) {
    if (!(error instanceof ReportProblem)) throw error;
    return { content: [{ type: "text", text: error.message }], isError: true };
  }
}
