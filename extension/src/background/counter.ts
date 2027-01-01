import type { Usage } from "../core/types";
import { addUse } from "../core/usage";
import type { Counting } from "../storage/keys";

/** Counting wakes up this often, so a crash loses at most this much. */
export const HEARTBEAT_MS = 30_000;
/** A longer silence means that the computer slept. That time was not use. */
const LONGEST_GAP_MS = 3 * HEARTBEAT_MS;

/** Adds the time since the last look to the sites that were in use then. */
export function settle(usage: Usage, counting: Counting | null, now: number, dayStartMinute: number): Usage {
  if (!counting || counting.sites.length === 0) return usage;
  const passed = now - counting.since;
  if (passed <= 0) return usage;
  const end = passed > LONGEST_GAP_MS ? counting.since + HEARTBEAT_MS : now;
  return addUse(usage, counting.sites, { start: counting.since, end }, dayStartMinute);
}
