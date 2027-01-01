import { closesAt, countedSites, nextClockChange, type Ending } from "../core/ahead";
import { ruleSite, type Facts } from "../core/decide";
import { joinPolicy } from "../core/policy";
import { HOUR, MINUTE } from "../core/time";
import { forgetBefore, oldestUse } from "../core/usage";
import { missingAccess } from "../storage/access";
import type { Counting, Saved } from "../storage/keys";
import { read, readCounting, save, saveCounting } from "../storage/store";
import { setHeartbeat, wakeAt } from "./alarms";
import { settle } from "./counter";
import { clearNetRules, updateNetRules } from "./net-rules";
import { oneAtATime } from "./one-at-a-time";
import { closeBlocked, openTabs, tabsInUse, type OpenTab } from "./tabs";
import { siteName } from "../site-name/site-name";
import { showInToolbar } from "./toolbar";
import { warn, warningDue } from "./warning";

/** The longest own day is under 36 hours; nothing older is needed. */
const KEEP_USE_MS = 48 * HOUR;
const CHECK_CLOSED_MS = 10_000;

/**
 * The heart of the extension. Every event ends up here: it looks at how things are now and makes
 * everything match. Because it never trusts what an earlier run left behind, a missed event or a
 * restart repairs itself on the next one.
 */
export const guard = oneAtATime(async () => {
  try {
    await makeItSo();
  } catch (error) {
    console.error(error);
    const { language } = await read("language");
    await showInToolbar({ state: "failed" }, language);
  }
});

async function makeItSo(): Promise<void> {
  const saved = await read("on", "language", "warn", "laptopRules", "phone", "usage");
  const counting = await readCounting();
  const now = Date.now();
  if (!saved.on) return standDown(saved, now);

  const policy = joinPolicy(saved.laptopRules, saved.phone?.rules ?? null);
  const usage = forgetBefore(settle(saved.usage, counting, now, policy.dayStartMinute), now - KEEP_USE_MS);
  const facts: Facts = { policy, usage, now };

  const tabs = await openTabs();
  const open = await closeBlocked(tabs, facts);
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
    wakeAt(nextMoment(inUse, facts, open.length < tabs.length), () => void guard()),
  ]);
  await updateToolbar(front, ending, facts, saved);
  if (saved.warn && front && ending && warningDue(counting, front.page.host, ending, now)) {
    warn(front.id, siteName(ruleSite(front.page.host, facts.policy.rules) ?? front.page.host), ending, saved.language);
  }
}

/** Off means off: nothing is blocked and nothing is counted. Only old use is still cleared away. */
async function standDown(saved: Pick<Saved, "language" | "usage">, now: number): Promise<void> {
  const usage = forgetBefore(saved.usage, now - KEEP_USE_MS);
  const oldest = oldestUse(usage);
  await Promise.all([
    clearNetRules(),
    saveCounting(null),
    setHeartbeat(false),
    save({ usage }),
    wakeAt(oldest === null ? null : oldest + KEEP_USE_MS + MINUTE, () => void guard()),
    showInToolbar({ state: "off" }, saved.language),
  ]);
}

async function updateToolbar(front: OpenTab | null, ending: Ending | null, facts: Facts, saved: Pick<Saved, "language">) {
  const missing = await missingAccess(facts.policy);
  const msLeft = ending ? ending.at - facts.now : null;
  await showInToolbar(
    missing.length > 0 ? { state: "needsAccess" } : { state: "on", tabId: front?.id ?? null, msLeft },
    saved.language,
  );
}

/** The next time to look again: a change by the clock, a site in use that closes, or its warning. */
function nextMoment(inUse: OpenTab[], facts: Facts, closedSome: boolean): number | null {
  const endings = inUse.flatMap((tab) => closesAt(tab.page.host, facts)?.at ?? []);
  // A page can hold on to its tab with "Leave site?", so check that the closed ones are really gone.
  const checkClosed = closedSome ? facts.now + CHECK_CLOSED_MS : 0;
  const moments = [checkClosed, nextClockChange(facts) ?? 0, ...endings, ...endings.map((end) => end - MINUTE)];
  const future = moments.filter((moment) => moment > facts.now);
  return future.length > 0 ? Math.min(...future) : null;
}
