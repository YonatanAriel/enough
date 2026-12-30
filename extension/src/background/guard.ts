import { closesAt, countedSites, nextClockChange, type Ending } from "../core/ahead";
import type { Facts } from "../core/decide";
import { joinPolicy } from "../core/policy";
import { HOUR, MINUTE } from "../core/time";
import { forgetBefore } from "../core/usage";
import { missingAccess, sitesOf } from "../storage/access";
import type { Counting, Saved } from "../storage/keys";
import { read, readCounting, save, saveCounting } from "../storage/store";
import { setHeartbeat, wakeAt } from "./alarms";
import { settle } from "./counter";
import { clearNetRules, updateNetRules } from "./net-rules";
import { oneAtATime } from "./one-at-a-time";
import { closeBlocked, openTabs, tabsInUse, type OpenTab } from "./tabs";
import { showInToolbar } from "./toolbar";
import { warn, warningDue } from "./warning";

/** The longest own day is under 36 hours; nothing older is needed. */
const KEEP_USE_MS = 48 * HOUR;

/**
 * The heart of the extension. Every event ends up here: it looks at how things are now and makes
 * everything match. Because it never trusts what an earlier run left behind, a missed event or a
 * restart repairs itself on the next one.
 */
export const guard = oneAtATime(async () => {
  const saved = await read("on", "language", "warn", "laptopRules", "phone", "usage");
  const counting = await readCounting();
  if (!saved.on) return standDown(saved);

  const now = Date.now();
  const usage = forgetBefore(settle(saved.usage, counting, now), now - KEEP_USE_MS);
  const facts: Facts = { policy: joinPolicy(saved.laptopRules, saved.phone?.rules ?? null), usage, now };

  const open = await closeBlocked(await openTabs(), facts);
  const { front, inUse } = await tabsInUse(open);
  const ending = front && closesAt(front.page.host, facts);
  const next: Counting = {
    sites: [...new Set(inUse.flatMap((tab) => countedSites(tab.page.host, facts)))].sort(),
    since: now,
    front: front && { host: front.page.host, closesAt: ending?.at ?? null },
  };

  await Promise.all([
    updateNetRules(facts),
    save({ usage }),
    saveCounting(next),
    setHeartbeat(next.sites.length > 0),
    wakeAt(nextMoment(inUse, facts), () => void guard()),
    updateToolbar(front, ending, facts, saved),
  ]);
  if (saved.warn && front && ending && warningDue(counting, front.page.host, ending, now)) {
    await warn(front.id, front.page.host.replace(/^www\./, ""), ending, saved.language);
  }
});

/** Off means off: nothing is blocked and nothing is counted. */
async function standDown(saved: Pick<Saved, "language">): Promise<void> {
  await Promise.all([
    clearNetRules(),
    saveCounting(null),
    setHeartbeat(false),
    wakeAt(null, () => undefined),
    showInToolbar({ state: "off" }, saved.language),
  ]);
}

async function updateToolbar(front: OpenTab | null, ending: Ending | null, facts: Facts, saved: Pick<Saved, "language">) {
  const missing = await missingAccess(sitesOf(facts.policy));
  const msLeft = ending ? ending.at - facts.now : null;
  await showInToolbar(
    missing.length > 0 ? { state: "needsAccess" } : { state: "on", tabId: front?.id ?? null, msLeft },
    saved.language,
  );
}

/** The next time to look again: a change by the clock, a site in use that closes, or its warning. */
function nextMoment(inUse: OpenTab[], facts: Facts): number | null {
  const endings = inUse.flatMap((tab) => closesAt(tab.page.host, facts)?.at ?? []);
  const moments = [nextClockChange(facts) ?? 0, ...endings, ...endings.map((end) => end - MINUTE)];
  const future = moments.filter((moment) => moment > facts.now);
  return future.length > 0 ? Math.min(...future) : null;
}
