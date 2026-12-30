import { blockedSites, type Facts } from "../core/decide";
import { sectionsById, type Section } from "../core/sections";

type NetRule = chrome.declarativeNetRequest.Rule;

/**
 * Hands Chrome the list of blocked sites. Chrome then sends a visit to the block page by itself,
 * before anything is loaded and even while this extension sleeps.
 */
export async function updateNetRules(facts: Facts): Promise<void> {
  const wanted = netRules(facts);
  const current = await chrome.declarativeNetRequest.getDynamicRules();
  if (sameRules(current, wanted)) return;
  await chrome.declarativeNetRequest.updateDynamicRules({
    removeRuleIds: current.map((rule) => rule.id),
    addRules: wanted,
  });
}

export async function clearNetRules(): Promise<void> {
  const current = await chrome.declarativeNetRequest.getDynamicRules();
  if (current.length === 0) return;
  await chrome.declarativeNetRequest.updateDynamicRules({ removeRuleIds: current.map((rule) => rule.id) });
}

export function netRules(facts: Facts): NetRule[] {
  const sites = blockedSites(facts);
  const sections = sectionsById(facts.policy.sections);
  return [
    ...(sites.length > 0 ? [toBlockPage(1, sites, "^https?://.*")] : []),
    ...sections.map((section, index) => toBlockPage(index + 2, [section.site], sectionPattern(section))),
  ];
}

export const sectionPattern = (section: Section): string =>
  `^https?://[^/]+/+(?:${section.folders.join("|")})(?:[/?#].*)?$`;

function toBlockPage(id: number, requestDomains: string[], regexFilter: string): NetRule {
  return {
    id,
    priority: 1,
    condition: { requestDomains, regexFilter, resourceTypes: ["main_frame" as chrome.declarativeNetRequest.ResourceType] },
    action: {
      type: "redirect" as chrome.declarativeNetRequest.RuleActionType,
      redirect: { regexSubstitution: `${chrome.runtime.getURL("blocked.html")}#\\0` },
    },
  };
}

function sameRules(a: NetRule[], b: NetRule[]): boolean {
  const essence = (rules: NetRule[]) =>
    rules.map((rule) => [rule.id, rule.condition.requestDomains, rule.condition.regexFilter, rule.action.redirect?.regexSubstitution]);
  return JSON.stringify(essence(a)) === JSON.stringify(essence(b));
}
