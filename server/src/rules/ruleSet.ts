export const FORMAT_VERSION = 1;

export const WEEKDAYS = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"] as const;
export type Weekday = (typeof WEEKDAYS)[number];

export const SECTIONS = [
  "INSTAGRAM_REELS",
  "INSTAGRAM_STORIES",
  "FACEBOOK_REELS",
  "FACEBOOK_STORIES",
  "YOUTUBE_SHORTS",
] as const;
export type Section = (typeof SECTIONS)[number];

/** The shared rules format, the same as RuleSet.kt in the phone app. */
export interface RuleSet {
  version: typeof FORMAT_VERSION;
  updatedAt?: string;
  dayStartMinute: number;
  dayStartChange?: DayStartChange;
  paused: boolean;
  sections: Section[];
  rules: Rule[];
}

export interface Rule {
  id: string;
  name: string;
  enabled: boolean;
  apps: string[];
  sites: string[];
  includeCompanionSites: boolean;
  limit?: DailyLimit;
  blockedHours: BlockedHours[];
}

export interface DailyLimit {
  minutes: number;
  byDay: Partial<Record<Weekday, number>>;
  shared: boolean;
}

export interface BlockedHours {
  days: Weekday[];
  startMinute: number;
  endMinute: number;
}

/** One longer or shorter day after the start hour was changed. */
export interface DayStartChange {
  previousMinute: number;
  /** Unix seconds. */
  todayEndsAt: number;
}
