import { afterAll, beforeAll, expect, it } from "vitest";
import { ToolArguments } from "../../src/mcp/arguments.ts";
import { TOOLS } from "../../src/mcp/tools.ts";
import { openSource } from "../../src/reports/source.ts";
import { NOW, saveHistory } from "./history.ts";
import { startServer, type TestServer } from "./testServer.ts";

let server: TestServer;
beforeAll(async () => void (server = await startServer()));
afterAll(() => server.stop());

/** The free plan counts every row that is looked at, so a report may only touch the rows it is about. */
it("no report walks through a whole table", async () => {
  await saveHistory(server.db, [["2026-12-29T12:00:00+02:00", "app:com.example", 60]]);
  const questions: [tool: string, args: object][] = [
    ...TOOLS.map(({ name }): [string, object] => [name, {}]),
    ["get_usage", { groupBy: "hour" }],
    ["get_usage", { groupBy: "target" }],
    ["get_usage", { target: "app:com.example" }],
  ];
  for (const [name, args] of questions) {
    for (const step of await planOf(name, args)) {
      expect(step, name).toMatch(/^(SEARCH|USE TEMP B-TREE|SCAN days VIRTUAL TABLE)/);
    }
  }
});

/** What the database says it does for everything that [name] asks it. */
async function planOf(name: string, args: object): Promise<string[]> {
  const explained: D1PreparedStatement[] = [];
  const watched = {
    prepare: (sql: string) => ({
      bind: (...values: unknown[]) => {
        explained.push(server.db.prepare(`EXPLAIN QUERY PLAN ${sql}`).bind(...values));
        return server.db.prepare(sql).bind(...values);
      },
    }),
    batch: (statements: D1PreparedStatement[]) => server.db.batch(statements),
  } as unknown as D1Database;

  const tool = TOOLS.find((candidate) => candidate.name === name);
  if (tool === undefined) throw new Error(`There is no tool ${name}.`);
  const source = { ...(await openSource(server.db, NOW)), db: watched };
  await tool.run(source, new ToolArguments(args, Object.keys(tool.properties)));
  const plans = await Promise.all(explained.map((statement) => statement.all<{ detail: string }>()));
  return plans.flatMap(({ results }) => results.map(({ detail }) => detail));
}
