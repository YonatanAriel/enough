import type { Origin, Policy, PolicyRule, RuleSet } from "./types";

/** Joins the rules of this laptop and of the phone. Both apply; the strictest wins when deciding. */
export function joinPolicy(laptop: RuleSet, phone: RuleSet | null): Policy {
  const phoneActive = phone !== null && !phone.paused ? phone : null;
  return {
    dayStartMinute: (phone ?? laptop).dayStartMinute,
    sections: [...new Set([...laptop.sections, ...(phoneActive?.sections ?? [])])],
    rules: [...tagged(laptop, "laptop"), ...(phoneActive ? tagged(phoneActive, "phone") : [])],
  };
}

function tagged(set: RuleSet, origin: Origin): PolicyRule[] {
  return set.rules.filter((rule) => rule.sites.length > 0).map((rule) => ({ ...rule, origin }));
}
