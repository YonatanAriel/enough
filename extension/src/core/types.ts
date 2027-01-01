/** The rules format shared by the phone, the server and this extension (version 1). */

export const WEEKDAYS = [
  "SUNDAY",
  "MONDAY",
  "TUESDAY",
  "WEDNESDAY",
  "THURSDAY",
  "FRIDAY",
  "SATURDAY",
] as const;
export type Weekday = (typeof WEEKDAYS)[number];

export const SECTION_IDS = [
  "INSTAGRAM_REELS",
  "INSTAGRAM_STORIES",
  "FACEBOOK_REELS",
  "FACEBOOK_STORIES",
  "YOUTUBE_SHORTS",
] as const;
export type SectionId = (typeof SECTION_IDS)[number];

/** Minutes after local midnight. An end before the start means the next morning; equal means 24 hours. */
export interface BlockedHours {
  days: Weekday[];
  startMinute: number;
  endMinute: number;
}

export interface DailyLimit {
  minutes: number;
  byDay?: Partial<Record<Weekday, number>>;
  /** true: all the sites of the rule share one time. false: each site has its own. */
  shared: boolean;
}

export interface Rule {
  id: string;
  name: string;
  enabled: boolean;
  /** Host names. Each one also covers its subdomains. */
  sites: string[];
  limit?: DailyLimit;
  blockedHours?: BlockedHours[];
}

export interface RuleSet {
  version: 1;
  dayStartMinute: number;
  paused: boolean;
  sections: SectionId[];
  rules: Rule[];
}

/** Where a rule was written. Phone rules are read-only here. */
export type Origin = "laptop" | "phone";
export type PolicyRule = Rule & { origin: Origin };

/** Everything that applies right now, whichever side it came from. */
export interface Policy {
  dayStartMinute: number;
  sections: SectionId[];
  rules: PolicyRule[];
}

/** The part of an address that blocking needs. */
export interface Page {
  host: string;
  path: string;
}

/** Seconds of use: the minute at which a piece of time starts (counted from 1970), then site. */
export type Usage = Record<string, Record<string, number>>;

export const emptyRuleSet = (): RuleSet => ({
  version: 1,
  dayStartMinute: 0,
  paused: false,
  sections: [],
  rules: [],
});
