import { sha256Hex } from "../crypto/digest.ts";

export const WINDOW_SECONDS = 15 * 60;
const PER_ADDRESS = 10;
const FOR_EVERYONE = 200;

/** Counts one try and says whether it may go on. An address over its own limit doesn't use up everyone's. */
export async function mayTry(db: D1Database, request: Request, now: number): Promise<boolean> {
  const address = await addressOf(request);
  return (await countTry(db, address, now)) <= PER_ADDRESS && (await countTry(db, "everyone", now)) <= FOR_EVERYONE;
}

export async function forgetTries(db: D1Database, request: Request): Promise<void> {
  await db
    .prepare("DELETE FROM attempts WHERE who = ?")
    .bind(await addressOf(request))
    .run();
}

async function countTry(db: D1Database, who: string, now: number): Promise<number> {
  const row = await db
    .prepare(
      `
      INSERT INTO attempts (who, count, window_ends_at) VALUES (?1, 1, ?2 + ?3)
      ON CONFLICT (who) DO UPDATE SET
        count = CASE WHEN window_ends_at <= ?2 THEN 1 ELSE count + 1 END,
        window_ends_at = CASE WHEN window_ends_at <= ?2 THEN ?2 + ?3 ELSE window_ends_at END
      RETURNING count`,
    )
    .bind(who, now, WINDOW_SECONDS)
    .first<{ count: number }>();
  return row?.count ?? Infinity;
}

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
