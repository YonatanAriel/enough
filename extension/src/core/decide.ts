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
/** Ordinary rules need a few steps. The cap keeps a strange set of rules from taking for ever. */
const MOST_STEPS = 100;

/** Is this page blocked right now, by what, and until when? null means it is open. */
export function blockOf(page: Page, facts: Facts): Block | null {
  const block = longestBlock(page.host, facts);
  if (block) return { kind: block.kind, rule: block.rule, until: reopensAt(page.host, facts, block.until) };

  const section = sectionOf(page);
  return section && facts.policy.sections.includes(section.id) ? { kind: "section", section } : null;
}

/** All the sites to block right now. */
export function blockedSites(facts: Facts): string[] {
  const blocks = facts.policy.rules.flatMap((rule) => blocksOf(rule, rule.sites, facts));
  return [...new Set(blocks.map(({ site }) => site))].sort();
}

export interface SiteBlock {
  kind: "hours" | "limit";
  rule: PolicyRule;
  site: string;
  until: number;
}

/** The blocks that one rule puts on these sites of its own. */
export function blocksOf(rule: PolicyRule, sites: string[], facts: Facts): SiteBlock[] {
  if (!rule.enabled || sites.length === 0) return [];
  const hours = hoursEnd(rule.blockedHours ?? [], facts.now);
  const day = ownDay(facts.now, facts.policy.dayStartMinute);
  const { limit } = rule;
  const shared = limit?.shared ? secondsLeft(rule, limit, "", facts, day) : null;

  return sites.flatMap((site): SiteBlock[] => {
    const spent = limit !== undefined && (shared ?? secondsLeft(rule, limit, site, facts, day)) <= 0;
    if (hours !== null && (!spent || hours >= day.end)) return [{ kind: "hours", rule, site, until: hours }];
    return spent ? [{ kind: "limit", rule, site, until: day.end }] : [];
  });
}

export function secondsLeft(rule: PolicyRule, limit: DailyLimit, site: string, facts: Facts, day: Span): number {
  const sites = limit.shared ? withoutCovered(rule.sites) : [site];
  return limitMinutes(limit, day) * 60 - secondsUsed(facts.usage, sites, day);
}

export function limitMinutes(limit: DailyLimit, day: Span): number {
  return limit.byDay?.[weekdayOf(day.start)] ?? limit.minutes;
}

function longestBlock(host: string, facts: Facts): SiteBlock | null {
  const blocks = facts.policy.rules.flatMap((rule) =>
    blocksOf(rule, rule.sites.filter((site) => siteCovers(site, host)), facts),
  );
  return blocks.reduce<SiteBlock | null>((a, b) => (a && a.until >= b.until ? a : b), null);
}

/** One block can end inside another, so walk from end to end until the site is really open. */
function reopensAt(host: string, facts: Facts, firstEnd: number): number | null {
  let end = firstEnd;
  for (let step = 0; step < MOST_STEPS && end - facts.now < HORIZON; step++) {
    const next = longestBlock(host, { ...facts, now: end });
    if (!next) return end;
    end = next.until;
  }
  return null;
}

/** The site as the owner wrote it in the rule. A visited host can hold words chosen by a stranger. */
export function ruleSite(host: string, rules: PolicyRule[]): string | undefined {
  return rules.flatMap((rule) => rule.sites).find((site) => siteCovers(site, host));
}
