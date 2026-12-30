import type { RuleSet } from "../rules/ruleSet.ts";

/** How blocking is doing, in the words of GuardHealth.kt. */
export const GUARD_STATES = ["RUNNING", "PAUSED", "OFF_BY_OWNER", "NOT_SET_UP", "STOPPED"] as const;
export type GuardState = (typeof GUARD_STATES)[number];

export const BLOCK_REASONS = ["DAILY_LIMIT", "BLOCKED_HOURS", "SECTION"] as const;

/** What the phone sends: the time zone always, everything else only when it changed. */
export interface Sync {
  timeZone: string;
  rules: RuleSet | undefined;
  health: Health | undefined;
  usage: UsageRow[];
  unlocks: UnlockRow[];
  blocks: BlockRow[];
  appNames: AppName[];
}

export interface Health {
  guard: GuardState;
  /** Unix seconds at which the guard last showed that it runs. */
  lastSeen: number;
}

export interface UsageRow {
  bucket: number;
  target: string;
  seconds: number;
}

export interface UnlockRow {
  bucket: number;
  count: number;
}

export interface BlockRow {
  /** Unix seconds. */
  at: number;
  target: string;
  reason: (typeof BLOCK_REASONS)[number];
}

export interface AppName {
  package: string;
  label: string;
}
