import { sameText, sha256Hex } from "../crypto/digest.ts";

/**
 * Letters that look like digits are read as those digits; case, spaces and dashes don't matter.
 * The key is 125 random bits, so a plain SHA-256 is enough. A password chosen by a person would need slow hashing,
 * and that doesn't fit into the 10 ms of computing time that a request gets on the free plan.
 */
export function normaliseOwnerKey(typed: string): string {
  return typed
    .toUpperCase()
    .replaceAll("O", "0")
    .replace(/[IL]/g, "1")
    .replace(/[^0-9A-Z]/g, "");
}

export async function isOwnerKey(typed: string, expectedHash: string | undefined): Promise<boolean> {
  const hash = await sha256Hex(normaliseOwnerKey(typed));
  return expectedHash !== undefined && sameText(hash, expectedHash.trim().toLowerCase());
}
