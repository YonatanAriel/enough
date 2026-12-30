import type { RuleSet } from "../core/types";
import { readRuleSet } from "../core/validate";
import type { SyncProblem } from "../storage/keys";

const TIMEOUT_MS = 15_000;
const LONGEST_ANSWER = 1_000_000;

export type Answer = { ruleSet: RuleSet } | { problem: SyncProblem };

/** The only request this extension makes. It carries the key and nothing about the owner. */
export async function fetchRules(address: string, key: string): Promise<Answer> {
  // Other characters can't travel in a header, so such a key was copied wrong.
  if (!/^[\x21-\x7e]+$/.test(key)) return { problem: "wrongKey" };
  try {
    const response = await fetch(new URL("/v1/rules", address), {
      headers: { Authorization: `Bearer ${key}` },
      // A redirect could carry the key to another place, and cookies would say more than needed.
      redirect: "error",
      credentials: "omit",
      cache: "no-store",
      referrerPolicy: "no-referrer",
      signal: AbortSignal.timeout(TIMEOUT_MS),
    });
    if (response.status === 401 || response.status === 403) return { problem: "wrongKey" };
    if (!response.ok) return { problem: "unreachable" };
    if (Number(response.headers.get("content-length")) > LONGEST_ANSWER) return { problem: "badAnswer" };
    const text = await response.text();
    return text.length > LONGEST_ANSWER ? { problem: "badAnswer" } : readRuleSet(parseJson(text));
  } catch {
    return { problem: "unreachable" };
  }
}

function parseJson(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}
