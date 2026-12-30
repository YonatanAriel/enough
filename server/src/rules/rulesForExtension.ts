import { companionSitesOf } from "./companionSites.ts";
import type { Rule, RuleSet } from "./ruleSet.ts";

/** A browser only knows websites, so each rule gets the sites of its apps. The apps themselves stay here. */
export function rulesForExtension(ruleSet: RuleSet): RuleSet {
  return { ...ruleSet, rules: ruleSet.rules.map((rule) => ({ ...rule, apps: [], sites: allSitesOf(rule) })) };
}

/** The sites of a rule together with those that belong to its apps. */
export function allSitesOf({ sites, apps, includeCompanionSites }: Rule): string[] {
  return includeCompanionSites ? [...new Set([...sites, ...apps.flatMap(companionSitesOf)])] : sites;
}
