import { blockOf, secondsLeft, type Facts } from "./decide";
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
  const blocks = rule.sites.map((site) => blockOf({ host: site, path: "/" }, alone));
  if (blocks.every((block) => block !== null)) {
    const until = blocks.map((block) => (block.kind === "section" ? null : block.until));
    return { state: "blocked", until: until.includes(null) ? null : Math.min(...(until as number[])) };
  }

  const open = rule.sites.filter((_, index) => blocks[index] === null);
  const day = ownDay(facts.now, facts.policy.dayStartMinute);
  const { limit } = rule;
  return {
    state: "open",
    secondsLeft: limit ? Math.min(...open.map((site) => secondsLeft(rule, limit, site, facts, day))) : null,
    closesAt: nextHoursStart(rule.blockedHours ?? [], facts.now),
  };
}
