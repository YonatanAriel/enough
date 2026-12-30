import { sha256Hex } from "../crypto/digest.ts";

const WINDOW_SECONDS = 15 * 60;
const PER_ADDRESS = 10;
const FOR_EVERYONE = 200;
const EVERYONE = "everyone";

/**
 * Counts one wrong try and says whether it was still within the limits. Over a limit nothing is written any more, so
 * a stranger can't use up the free plan's writes. The right key never comes here, so nobody can lock the owner out.
 */
export async function countWrongTry(db: D1Database, request: Request, now: number): Promise<boolean> {
  const address = await addressOf(request);
  if (await isOverLimit(db, address, now)) return false;
  await db.batch([address, EVERYONE].map((who) => db.prepare(COUNT_TRY).bind(who, now, WINDOW_SECONDS)));
  return true;
}

async function isOverLimit(db: D1Database, address: string, now: number): Promise<boolean> {
  const row = await db
    .prepare(
      `
      SELECT 1 FROM attempts
      WHERE window_ends_at > ?1 AND ((who = ?2 AND count >= ?3) OR (who = ?4 AND count >= ?5))`,
    )
    .bind(now, address, PER_ADDRESS, EVERYONE, FOR_EVERYONE)
    .first();
  return row !== null;
}

const COUNT_TRY = `
  INSERT INTO attempts (who, count, window_ends_at) VALUES (?1, 1, ?2 + ?3)
  ON CONFLICT (who) DO UPDATE SET
    count = CASE WHEN window_ends_at <= ?2 THEN 1 ELSE count + 1 END,
    window_ends_at = CASE WHEN window_ends_at <= ?2 THEN ?2 + ?3 ELSE window_ends_at END`;

/** One home has a whole /64 of IPv6 addresses, so they count as one. */
async function addressOf(request: Request): Promise<string> {
  const ip = request.headers.get("CF-Connecting-IP") ?? "unknown";
  const network = ip.includes(":") ? expandIpv6(ip).slice(0, 4).join(":") : ip;
  return `address:${(await sha256Hex(network)).slice(0, 32)}`;
}

function expandIpv6(ip: string): string[] {
  const [head = "", tail] = ip.split("::");
  const [start, end] = [head, tail ?? ""].map((part) => part.split(":").filter(Boolean)) as [string[], string[]];
  const gap = tail === undefined ? 0 : Math.max(0, 8 - start.length - end.length);
  return [...start, ...new Array<string>(gap).fill("0"), ...end];
}
