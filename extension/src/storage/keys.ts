import { emptyRuleSet, type RuleSet, type Usage } from "../core/types";

export type Language = "he" | "en";
export type SyncProblem = "wrongKey" | "unreachable" | "badAnswer" | "newerVersion";

/** The phone's rules, as last received from the owner's own server. */
export interface PhoneLink {
  address: string;
  rules: RuleSet | null;
  checkedAt: number | null;
  problem: SyncProblem | null;
}

/** Kept on this computer. Survives a restart. */
export interface Saved {
  on: boolean;
  language: Language;
  warn: boolean;
  laptopRules: RuleSet;
  usage: Usage;
  phone: PhoneLink | null;
  /** On its own, so screens that show the rules never load it. */
  phoneKey: string | null;
}

/** What is being counted at the moment. Gone when Chrome closes. */
export interface Counting {
  sites: string[];
  since: number;
  /** The site in front and when it would close, as seen last time. Decides whether a warning is due. */
  front: { host: string; closesAt: number | null } | null;
}

export const savedDefaults = (): Saved => ({
  on: true,
  language: "he",
  warn: true,
  laptopRules: emptyRuleSet(),
  usage: {},
  phone: null,
  phoneKey: null,
});
