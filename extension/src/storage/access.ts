import { sectionsById } from "../core/sections";
import type { Policy, RuleSet } from "../core/types";

/**
 * Access to sites. The extension starts with none and asks for each site when it is added,
 * so Chrome itself keeps every other site out of its reach.
 */
export const patternFor = (site: string): string =>
  /^[\d.]+$/.test(site) ? `*://${site}/*` : `*://*.${site}/*`;

/** Every site that these rules name, also in rules that are switched off for now. */
export function sitesOf(...sets: (Pick<RuleSet, "rules" | "sections"> | null | undefined)[]): string[] {
  const present = sets.filter((set) => set != null);
  const sections = sectionsById(present.flatMap((set) => set.sections));
  return [...new Set([...present.flatMap((set) => set.rules.flatMap((rule) => rule.sites)), ...sections.map(({ site }) => site)])];
}

/** Sites that should be blocked or counted now, but that Chrome keeps from us. Rules that are off don't matter yet. */
export async function missingAccess(policy: Policy): Promise<string[]> {
  return withoutAccess(sitesOf({ ...policy, rules: policy.rules.filter((rule) => rule.enabled) }));
}

async function withoutAccess(sites: string[]): Promise<string[]> {
  // Nearly always everything is allowed, and then one question to Chrome is enough.
  if (await chrome.permissions.contains({ origins: sites.map(patternFor) })) return [];
  const allowed = await Promise.all(sites.map((site) => chrome.permissions.contains({ origins: [patternFor(site)] })));
  return sites.filter((_, index) => !allowed[index]);
}

/** Has to be called straight from a click, or Chrome refuses to ask. */
export async function askAccess(sites: string[]): Promise<boolean> {
  if (sites.length === 0) return true;
  // A refusal of the question itself counts as "no": the screens then keep showing what is missing.
  return chrome.permissions.request({ origins: sites.map(patternFor) }).catch(() => false);
}

/** Gives back access that no rule needs any more. */
export async function returnUnused(sites: string[], serverAddress: string | null): Promise<void> {
  const needed = new Set(sites.map(patternFor));
  if (serverAddress) needed.add(serverPattern(serverAddress));
  const { origins = [] } = await chrome.permissions.getAll();
  const unused = origins.filter((origin) => !needed.has(origin));
  if (unused.length > 0) await chrome.permissions.remove({ origins: unused });
}

export function serverPattern(address: string): string {
  const { protocol, hostname } = new URL(address);
  return `${protocol}//${hostname}/*`;
}
