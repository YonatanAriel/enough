import { companionSitesOf } from "./companionSites.ts";
import type { Rule, RuleSet } from "./ruleSet.ts";

/** A browser only knows websites, so each rule gets the sites of its apps. */
export function rulesForExtension(ruleSet: RuleSet): RuleSet {
  return { ...ruleSet, rules: ruleSet.rules.map(withCompanionSites) };
}

function withCompanionSites(rule: Rule): Rule {
  if (!rule.includeCompanionSites) return rule;
  return { ...rule, sites: [...new Set([...rule.sites, ...rule.apps.flatMap(companionSitesOf)])] };
}
