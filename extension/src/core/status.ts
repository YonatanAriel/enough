import { blockOf, blocksOf, secondsLeft, type Facts, type SiteBlock } from "./decide";
import { nextHoursStart } from "./hours";
import { ownDay } from "./time";
import type { PolicyRule } from "./types";

/** One line about a rule, for the lists. */
export type RuleStatus =
  | { state: "off" }
  | { state: "blocked"; until: number | null }
  | { state: "open"; secondsLeft: number | null; closesAt: number | null };

export function ruleStatus(rule: PolicyRule, facts: Facts): RuleStatus {
  if (!rule.enabled) return { state: "off" };

  // Judge the rule alone: another rule on the same site has its own line.
  const alone: Facts = { ...facts, policy: { ...facts.policy, sections: [], rules: [rule] } };
  const blocks = blocksOf(rule, rule.sites, alone);
  if (blocks.length === rule.sites.length) return { state: "blocked", until: firstOpening(blocks, alone) };

  const blocked = new Set(blocks.map(({ site }) => site));
  const open = rule.sites.filter((site) => !blocked.has(site));
  const day = ownDay(facts.now, facts.policy.dayStartMinute);
  const { limit } = rule;
  return {
    state: "open",
    secondsLeft: limit ? Math.min(...open.map((site) => secondsLeft(rule, limit, site, facts, day))) : null,
    closesAt: nextHoursStart(rule.blockedHours ?? [], facts.now),
  };
}

/** Sites whose blocks end together also open together, so one of each group is enough. */
function firstOpening(blocks: SiteBlock[], facts: Facts): number | null {
  const groups = new Map(blocks.map((block) => [block.until, block.site]));
  const openings = [...groups.values()].map((site) => {
    const block = blockOf({ host: site, path: "/" }, facts);
    return block && block.kind !== "section" ? block.until : null;
  });
  const known = openings.filter((moment) => moment !== null);
  return known.length > 0 ? Math.min(...known) : null;
}
