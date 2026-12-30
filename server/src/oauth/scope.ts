/** The only thing that can be allowed: reading. */
export const SCOPE = "usage:read";

/** The address that tokens are issued for. A token for another address is worth nothing here. */
export function resourceOf(origin: string): string {
  return `${origin}/mcp`;
}

/** A missing resource means the only one there is. */
export function isOurResource(wanted: string | undefined, origin: string): boolean {
  if (wanted === undefined) return true;
  return URL.canParse(wanted) && new URL(wanted).href.replace(/\/$/, "") === resourceOf(origin);
}
