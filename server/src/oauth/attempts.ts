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
  const counted = await db
    .prepare(COUNT_TRY)
    .bind(await addressOf(request), EVERYONE, PER_ADDRESS, FOR_EVERYONE, now, now + WINDOW_SECONDS)
    .run();
  return counted.meta.changes > 0;
}

/**
 * Counts the try for the address and for everyone, or for neither. The limits are part of the one statement that
 * writes, so tries that arrive at the same moment can't all slip through between a look and a write.
 */
const COUNT_TRY = `
  INSERT INTO attempts (who, count, window_ends_at)
  SELECT value, 1, ?6 FROM json_each(json_array(?1, ?2))
  WHERE NOT EXISTS (
    SELECT 1 FROM attempts
    WHERE who IN (?1, ?2) AND window_ends_at > ?5 AND count >= CASE who WHEN ?2 THEN ?4 ELSE ?3 END)
  ON CONFLICT (who) DO UPDATE SET
    count = CASE WHEN window_ends_at <= ?5 THEN 1 ELSE count + 1 END,
    window_ends_at = CASE WHEN window_ends_at <= ?5 THEN ?6 ELSE window_ends_at END`;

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
