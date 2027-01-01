import { WEEKDAYS, emptyRuleSet, type Rule, type RuleSet, type Usage } from "../../src/core/types";
import { MINUTE } from "../../src/core/time";
import { pieceAt } from "../../src/core/usage";

export const rule = (part: Partial<Rule>): Rule => ({ id: "rule-1", name: "", enabled: true, sites: ["instagram.com"], ...part });

export const ruleSet = (rules: Rule[], part: Partial<RuleSet> = {}): RuleSet => ({ ...emptyRuleSet(), rules, ...part });

/** Blocked right now and for hours to come, whatever the time at which the test runs. */
export const blockedNow = (): Rule => rule({ blockedHours: [hoursAround(-60, 180)] });

export function hoursAround(fromMinutes: number, toMinutes: number) {
  const minuteAt = (offset: number) => {
    const date = new Date(Date.now() + offset * 60_000);
    return date.getHours() * 60 + date.getMinutes();
  };
  return { days: [...WEEKDAYS], startMinute: minuteAt(fromMinutes), endMinute: minuteAt(toMinutes) };
}

/** A limit of 30 minutes with only this many seconds left. Its day starts now, so midnight can't get in the way. */
export function almostOver(secondsLeft: number, site = "instagram.com"): { laptopRules: RuleSet; usage: Usage } {
  const now = new Date();
  const dayStartMinute = Math.floor((now.getHours() * 60 + now.getMinutes()) / 15) * 15;
  return {
    laptopRules: ruleSet([rule({ sites: [site], limit: { minutes: 30, shared: true } })], { dayStartMinute }),
    usage: { [pieceAt(Date.now(), dayStartMinute).start / MINUTE]: { [site]: 30 * 60 - secondsLeft } },
  };
}
