import { afterAll, beforeAll, expect, it } from "vitest";
import { cleanUp } from "../../src/history/retention.ts";
import { startServer, type TestServer } from "./testServer.ts";

const ROWS = 20_000;
const NAMES = 100;

let server: TestServer;
beforeAll(async () => void (server = await startServer()));
afterAll(() => server.stop());

/** The free plan counts every row that is looked at. Looking through the history once per name would be millions. */
it("the nightly cleaning reads the history once, however many names there are", async () => {
  const numbers = "WITH RECURSIVE numbers (n) AS (SELECT 0 UNION ALL SELECT n + 1 FROM numbers WHERE n < ? - 1)";
  await server.db.batch([
    server.db
      .prepare(`INSERT INTO usage ${numbers} SELECT 1000000 + n, 'app:used' || (n % ${NAMES / 2}), 60 FROM numbers`)
      .bind(ROWS),
    server.db.prepare(`INSERT INTO app_names ${numbers} SELECT 'used' || n, 'Name' FROM numbers`).bind(NAMES),
  ]);
  const costs: D1Meta[] = [];
  const watched = {
    prepare: (sql: string) => server.db.prepare(sql),
    batch: async (statements: D1PreparedStatement[]) => {
      const results = await server.db.batch(statements);
      costs.push(...results.map(({ meta }) => meta));
      return results;
    },
  } as unknown as D1Database;

  await cleanUp(watched, 1_000_000 * 900);
  const sum = (field: "rows_read" | "rows_written") => costs.reduce((total, cost) => total + cost[field], 0);
  expect(await server.db.prepare("SELECT count(*) AS n FROM app_names").first("n")).toBe(NAMES / 2);
  expect(sum("rows_read")).toBeLessThan(ROWS * 1.1);
  expect(sum("rows_written")).toBe(NAMES / 2);
});
