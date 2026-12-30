import { ruleSite } from "../../core/decide";
import { sectionOf } from "../../core/sections";
import { parsePage } from "../../core/sites";
import type { Page, Policy } from "../../core/types";

export interface Target {
  address: string;
  page: Page;
}

/**
 * The address this page stands in for. Any website can open this page with an address of its own
 * choice, so only a normal web address is accepted, and it is offered only when the rules name its site.
 */
export function readTarget(hash: string): Target | null {
  const address = hash.slice(1);
  const page = parsePage(address);
  return page && { address: new URL(address).href, page };
}

/** The owner's own name for the site, or null when no rule and no section of theirs covers it. */
export function knownSite({ page }: Target, policy: Policy): string | null {
  const section = sectionOf(page);
  return ruleSite(page.host, policy.rules) ?? (section && policy.sections.includes(section.id) ? section.site : null);
}
