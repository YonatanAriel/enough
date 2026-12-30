import { secondsLeft, type Facts } from "./decide";
import { nextHoursStart, spansAround } from "./hours";
import { siteCovers } from "./sites";
import { ownDay } from "./time";
import type { PolicyRule } from "./types";

export interface Ending {
  at: number;
  kind: "limit" | "hours";
}

/** When an open site will close if it stays in use, or null when nothing is coming. */
export function closesAt(host: string, facts: Facts): Ending | null {
  const endings = rulesOn(host, facts).flatMap(({ rule, site }) => ruleEndings(rule, site, facts));
  return endings.reduce<Ending | null>((a, b) => (a && a.at <= b.at ? a : b), null);
}

/** Sites whose time has to be counted while this host is in use. */
export function countedSites(host: string, facts: Facts): string[] {
  return [...new Set(rulesOn(host, facts).filter(({ rule }) => rule.limit).map(({ site }) => site))].sort();
}

/** The next moment at which some answer changes by the clock alone. */
export function nextClockChange(facts: Facts): number | null {
  const { policy, now } = facts;
  const active = policy.rules.filter((rule) => rule.enabled);
  const moments = active.flatMap((rule) =>
    spansAround(rule.blockedHours ?? [], now).flatMap((span) => [span.start, span.end]),
  );
  if (active.some((rule) => rule.limit)) moments.push(ownDay(now, policy.dayStartMinute).end);
  const future = moments.filter((moment) => moment > now);
  return future.length ? Math.min(...future) : null;
}

function rulesOn(host: string, facts: Facts): { rule: PolicyRule; site: string }[] {
  return facts.policy.rules
    .filter((rule) => rule.enabled)
    .flatMap((rule) => rule.sites.filter((site) => siteCovers(site, host)).map((site) => ({ rule, site })));
}

function ruleEndings(rule: PolicyRule, site: string, facts: Facts): Ending[] {
  const endings: Ending[] = [];
  const hours = nextHoursStart(rule.blockedHours ?? [], facts.now);
  if (hours !== null) endings.push({ at: hours, kind: "hours" });
  if (rule.limit) {
    const day = ownDay(facts.now, facts.policy.dayStartMinute);
    const at = facts.now + secondsLeft(rule, rule.limit, site, facts, day) * 1000;
    // Time that would last past the end of the day never runs out today.
    if (at < day.end) endings.push({ at, kind: "limit" });
  }
  return endings;
}
