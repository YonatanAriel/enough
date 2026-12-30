import { loadPhone } from "../history/phone.ts";
import { oldestKept } from "../history/retention.ts";
import { storeSync } from "../history/storeSync.ts";
import { endAllGrants, wipeAll } from "../history/wipe.ts";
import { readJson } from "../http/body.ts";
import type { Visit } from "../http/route.ts";
import { requireKey } from "../keys/deviceKeys.ts";
import { isLateCopy } from "../rules/lateCopy.ts";
import { bucketAt } from "../time/bucket.ts";
import { MAX_BODY_BYTES } from "./limits.ts";
import { parseSync } from "./parseSync.ts";
import type { Sync } from "./sync.ts";

/** A phone clock may be a little ahead. Anything later than this is a wrong clock, not history. */
const MAX_AHEAD_SECONDS = 24 * 60 * 60;

/** POST /v1/sync: saves what the phone sends. Sending the same thing again changes nothing. */
export async function postSync({ request, env, now }: Visit): Promise<Response> {
  await requireKey("phone", request, env);
  const sent = parseSync(await readJson(request, MAX_BODY_BYTES));
  const kept = withinHistory(sent, now);
  await storeSync(env.DB, await withoutLateRules(kept, env.DB, now), now);
  return Response.json({ ok: true, ignored: countRows(sent) - countRows(kept) });
}

/** DELETE /v1/data: "Delete my data" on the phone. */
export async function deleteData({ request, env }: Visit): Promise<Response> {
  await requireKey("phone", request, env);
  await wipeAll(env.DB);
  return Response.json({ ok: true });
}

/** DELETE /v1/connections: signs out every assistant and keeps the history. */
export async function deleteConnections({ request, env }: Visit): Promise<Response> {
  await requireKey("phone", request, env);
  await endAllGrants(env.DB);
  return Response.json({ ok: true });
}

async function withoutLateRules(sync: Sync, db: D1Database, now: number): Promise<Sync> {
  if (sync.rules === undefined) return sync;
  const stored = (await loadPhone(db))?.rules;
  const isLate = stored !== undefined && isLateCopy(sync.rules, sync.health, stored, now);
  return isLate ? { ...sync, rules: undefined } : sync;
}

function withinHistory(sync: Sync, now: number): Sync {
  const [oldest, newest] = [oldestKept(now), now + MAX_AHEAD_SECONDS];
  const isKept = (row: { bucket: number }) => row.bucket >= bucketAt(oldest) && row.bucket <= bucketAt(newest);
  return {
    ...sync,
    usage: sync.usage.filter(isKept),
    unlocks: sync.unlocks.filter(isKept),
    blocks: sync.blocks.filter(({ at }) => at >= oldest && at <= newest),
  };
}

function countRows({ usage, unlocks, blocks }: Sync): number {
  return usage.length + unlocks.length + blocks.length;
}
