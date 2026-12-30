import type { Facts } from "../../src/core/decide";
import type { Policy, PolicyRule, Usage, Weekday } from "../../src/core/types";
import { WEEKDAYS } from "../../src/core/types";
import { BUCKET } from "../../src/core/usage";

export const EVERY_DAY: Weekday[] = [...WEEKDAYS];

/** A local moment, such as at("2027-01-03 22:00"). 3 January 2027 is a Sunday. */
export const at = (text: string) => new Date(text.replace(" ", "T")).getTime();

export function rule(part: Partial<PolicyRule>): PolicyRule {
  return { id: "r", name: "Rule", enabled: true, sites: ["example.com"], origin: "laptop", ...part };
}

export function facts(now: string, rules: PolicyRule[], usage: Usage = {}, policy: Partial<Policy> = {}): Facts {
  return { now: at(now), usage, policy: { dayStartMinute: 0, sections: [], rules, ...policy } };
}

export function used(when: string, site: string, minutes: number): Usage {
  return { [Math.floor(at(when) / BUCKET)]: { [site]: minutes * 60 } };
}
