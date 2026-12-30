import { hoursEnd } from "./hours";
import { sectionOf, type Section } from "./sections";
import { siteCovers, withoutCovered } from "./sites";
import { ownDay, weekdayOf, type Span } from "./time";
import type { DailyLimit, Page, Policy, PolicyRule, Usage } from "./types";
import { secondsUsed } from "./usage";

export interface Facts {
  policy: Policy;
  usage: Usage;
  now: number;
}

export type Block =
  | { kind: "hours" | "limit"; rule: PolicyRule; until: number | null }
  | { kind: "section"; section: Section };

/** Looking further ahead than this is "always". */
const HORIZON = 8 * 24 * 3_600_000;

/** Is this page blocked right now, by what, and until when? null means it is open. */
export function blockOf(page: Page, facts: Facts): Block | null {
  const block = longestBlock(page.host, facts);
  if (block) return { ...block, until: reopensAt(page.host, facts, block.until) };

  const section = sectionOf(page);
  return section && facts.policy.sections.includes(section.id) ? { kind: "section", section } : null;
}

/** All the sites to block right now. */
export function blockedSites(facts: Facts): string[] {
  const sites = facts.policy.rules.flatMap((rule) =>
    rule.enabled ? rule.sites.filter((site) => siteBlock(rule, site, facts)) : [],
  );
  return [...new Set(sites)].sort();
}

/** The block a rule puts on one of its own sites. */
export function siteBlock(rule: PolicyRule, site: string, facts: Facts) {
  const hours = hoursEnd(rule.blockedHours ?? [], facts.now);
  const day = ownDay(facts.now, facts.policy.dayStartMinute);
  const spent = rule.limit !== undefined && secondsLeft(rule, rule.limit, site, facts, day) <= 0;
  if (hours !== null && (!spent || hours >= day.end)) return { kind: "hours" as const, rule, until: hours };
  return spent ? { kind: "limit" as const, rule, until: day.end } : null;
}

export function secondsLeft(rule: PolicyRule, limit: DailyLimit, site: string, facts: Facts, day: Span): number {
  const sites = limit.shared ? withoutCovered(rule.sites) : [site];
  return limitMinutes(limit, day) * 60 - secondsUsed(facts.usage, sites, day);
}

export function limitMinutes(limit: DailyLimit, day: Span): number {
  return limit.byDay?.[weekdayOf(day.start)] ?? limit.minutes;
}

function longestBlock(host: string, facts: Facts) {
  const blocks = facts.policy.rules
    .filter((rule) => rule.enabled)
    .flatMap((rule) => rule.sites.filter((site) => siteCovers(site, host)).map((site) => siteBlock(rule, site, facts)))
    .filter((block) => block !== null);
  return blocks.reduce<(typeof blocks)[number] | null>((a, b) => (a && a.until >= b.until ? a : b), null);
}

/** One block can end inside another, so walk from end to end until the site is really open. */
function reopensAt(host: string, facts: Facts, firstEnd: number): number | null {
  let end = firstEnd;
  while (end - facts.now < HORIZON) {
    const next = longestBlock(host, { ...facts, now: end });
    if (!next) return end;
    end = next.until;
  }
  return null;
}
