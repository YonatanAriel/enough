import { parsePage } from "../../core/sites";
import type { Page } from "../../core/types";

export interface Target {
  address: string;
  page: Page;
}

/**
 * The address this page stands in for. Any website can open this page with an address of its own
 * choice, so only a normal web address is accepted, and it is never used before the rules confirm it.
 */
export function readTarget(hash: string): Target | null {
  const address = hash.slice(1);
  const page = parsePage(address);
  return page && { address: new URL(address).href, page };
}
