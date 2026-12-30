import type { Health } from "../sync/sync.ts";
import type { RuleSet } from "./ruleSet.ts";

/** A late request is minutes old at most, because the phone gives up on it long before. */
const CLOCK_TOLERANCE_SECONDS = 10 * 60;

/**
 * True when [sent] is an earlier version of [stored] that arrived late, after a newer one.
 *
 * `updatedAt` comes from the phone's clock, which its owner can set back, and then new rules look old. Dropping those
 * would leave the browser with the wrong rules, so an older version is only refused when both clocks agree that it is:
 * the stored time isn't in the future, and the guard was last seen at about the present time.
 */
export function isLateCopy(sent: RuleSet, health: Health | undefined, stored: RuleSet, now: number): boolean {
  const [sentAt, storedAt] = [secondsOf(sent.updatedAt), secondsOf(stored.updatedAt)];
  if (sentAt === null || storedAt === null || sentAt >= storedAt || storedAt > now) return false;
  return health !== undefined && Math.abs(now - health.lastSeen) <= CLOCK_TOLERANCE_SECONDS;
}

function secondsOf(updatedAt: string | undefined): number | null {
  const millis = Date.parse(updatedAt ?? "");
  return Number.isNaN(millis) ? null : millis / 1000;
}
