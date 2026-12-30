import { storeSync } from "../../src/history/storeSync.ts";
import { parseSync } from "../../src/sync/parseSync.ts";
import { BUCKET_SECONDS } from "../../src/time/bucket.ts";
import { CHROME, INSTAGRAM, sampleRules } from "../sampleSync.ts";

/** Any moment, written with its own offset. */
export const at = (iso: string) => Date.parse(iso) / 1000;

export const NOW = at("2026-12-30T10:00:00+02:00");

export type Use = [iso: string, target: string, seconds: number];

/** Saves what a phone in Jerusalem would send, with a day that starts at 03:00. */
export async function saveHistory(db: D1Database, uses: Use[], more: object = {}): Promise<void> {
  const usage = uses.map(([iso, target, seconds]) => ({ bucket: at(iso) / BUCKET_SECONDS, target, seconds }));
  const appNames = { [INSTAGRAM]: "Instagram", [CHROME]: "Chrome" };
  const sync = { version: 1, timeZone: "Asia/Jerusalem", rules: sampleRules(), usage, appNames, ...more };
  await storeSync(db, parseSync(sync), NOW);
}
