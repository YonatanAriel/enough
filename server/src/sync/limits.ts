/** The most that one sync may hold, chosen to fit into 10 ms. A phone that was offline for long sends several. */
export const MAX_BODY_BYTES = 128 * 1024;

export const MAX_ITEMS = {
  usage: 1000,
  unlocks: 200,
  blocks: 500,
  appNames: 500,
} as const;

/** The same numbers as in RuleLimits.kt; a test compares them. The browser extension refuses longer lists too. */
export const RULE_LIMITS = {
  rules: 50,
  /** Apps, and also sites together with those that belong to the apps. */
  targetsPerRule: 200,
  sites: 1000,
  blockedHoursPerRule: 14,
} as const;

export const MAX_NAME_LENGTH = 100;

export const MINUTES_PER_DAY = 24 * 60;

/** Unix seconds up to the year 2100. */
export const MAX_TIME = 4_102_444_800;
