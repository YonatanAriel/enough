import { fileURLToPath } from "node:url";
import { createTestHarness, unstable_readConfig } from "wrangler";
import type { Env } from "../../src/env.ts";
import { newKeys, type NewKeys } from "../../scripts/newKeys.ts";

/** The address the Worker believes it is reached at. */
export const ORIGIN = "https://enough.test";

const CONFIG_PATH = fileURLToPath(new URL("../../wrangler.jsonc", import.meta.url));

/** The real Worker in Cloudflare's own runtime on this computer, with an empty local database. */
export interface TestServer {
  keys: NewKeys;
  db: D1Database;
  send(path: string, init?: RequestInit, origin?: string): Promise<Response>;
  /** Everything the Worker wrote to its log. */
  log(): string;
  runNightlyCleaning(at: Date): Promise<void>;
  empty(): Promise<void>;
  stop(): Promise<void>;
}

/** With [protocol] "http" the Worker sees plain requests, as it does under `wrangler dev`. */
export async function startServer(protocol: "https" | "http" = "https"): Promise<TestServer> {
  const keys = await newKeys();
  const { name, main, compatibility_date, d1_databases, vars } = unstable_readConfig({ config: CONFIG_PATH });
  const config = {
    ...{ name, main: main ?? "", compatibility_date: compatibility_date ?? "", d1_databases },
    vars: { ...vars, ...keys.hashes },
    dev: { upstream_protocol: protocol },
  };
  const harness = createTestHarness({ workers: [{ config }] });
  await harness.listen();
  const worker = harness.getWorker<Env>();
  await worker.applyD1Migrations("DB");
  const db = (await worker.getEnv()).DB as unknown as D1Database;
  return {
    keys,
    db,
    send: (path, init, origin = ORIGIN) =>
      harness.fetch(origin + path, { redirect: "manual", ...init } as never) as unknown as Promise<Response>,
    log: () => JSON.stringify(harness.getLogs()),
    runNightlyCleaning: async (at) => void (await worker.scheduled({ scheduledTime: at, cron: "23 2 * * *" })),
    empty: () => empty(db),
    stop: () => harness.close(),
  };
}

async function empty(db: D1Database): Promise<void> {
  const tables = ["usage", "unlocks", "blocks", "app_names", "phone", "grants", "attempts"];
  await db.batch(tables.map((table) => db.prepare(`DELETE FROM ${table}`)));
}

export function asJson(method: string, key: string | null, body?: unknown): RequestInit {
  return {
    method,
    headers: { ...(key === null ? {} : { Authorization: `Bearer ${key}` }), "Content-Type": "application/json" },
    ...(body === undefined ? {} : { body: typeof body === "string" ? body : JSON.stringify(body) }),
  };
}
