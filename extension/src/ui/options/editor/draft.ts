import { parseSite, type SiteProblem } from "../../../core/sites";
import { DAY_MINUTES } from "../../../core/time";
import { MAX_SITES } from "../../../core/validate";
import { WEEKDAYS, type BlockedHours, type Rule, type Weekday } from "../../../core/types";

/** A rule while it is being edited: numbers are still text, and switched-off parts keep what was typed. */
export interface Draft {
  id: string;
  enabled: boolean;
  name: string;
  sites: string[];
  /** Typed in the sites field and not added yet. */
  pending: string;
  limitOn: boolean;
  minutes: string;
  byDayOn: boolean;
  byDay: Partial<Record<Weekday, string>>;
  shared: boolean;
  hoursOn: boolean;
  hours: BlockedHours[];
}

export type DraftProblem =
  | { kind: SiteProblem; text: string }
  | { kind: "noSites" | "tooManySites" | "noTimes" | "noDays" | "badMinutes" };

/** Days are left for the owner to choose; the hours are only where the handles start. */
export const newHours = (): BlockedHours => ({ days: [], startMinute: 22 * 60, endMinute: 7 * 60 });

export function draftOf(rule: Rule | null): Draft {
  const byDay = Object.entries(rule?.limit?.byDay ?? {}).map(([day, minutes]) => [day, String(minutes)]);
  return {
    id: rule?.id ?? crypto.randomUUID(),
    enabled: rule?.enabled ?? true,
    name: rule?.name ?? "",
    sites: rule?.sites ?? [],
    pending: "",
    limitOn: rule?.limit !== undefined,
    minutes: rule?.limit ? String(rule.limit.minutes) : "",
    byDayOn: byDay.length > 0,
    byDay: Object.fromEntries(byDay),
    shared: rule?.limit?.shared ?? true,
    hoursOn: rule?.blockedHours !== undefined,
    hours: rule?.blockedHours ?? [newHours()],
  };
}

/** Moves what was typed into the list. One bad address keeps all of them in the field, to be fixed. */
export function addPending(draft: Draft): Draft | { problem: DraftProblem } {
  const typed = draft.pending.split(/[\s,;]+/).filter(Boolean);
  if (typed.length > MAX_SITES) return { problem: { kind: "tooManySites" } };
  const sites = [...draft.sites];
  for (const text of typed) {
    const result = parseSite(text);
    if ("problem" in result) return { problem: { kind: result.problem, text } };
    if (!sites.includes(result.site)) sites.push(result.site);
  }
  return { ...draft, sites, pending: "" };
}

export function ruleOf(typed: Draft): { rule: Rule } | { problem: DraftProblem } {
  const draft = addPending(typed);
  if ("problem" in draft) return draft;
  if (draft.sites.length === 0) return { problem: { kind: "noSites" } };
  if (draft.sites.length > MAX_SITES) return { problem: { kind: "tooManySites" } };
  if (!draft.limitOn && !draft.hoursOn) return { problem: { kind: "noTimes" } };
  if (draft.hoursOn && draft.hours.some(({ days }) => days.length === 0)) return { problem: { kind: "noDays" } };

  const { id, enabled, sites } = draft;
  const rule: Rule = { id, enabled, sites, name: draft.name.trim() };
  if (draft.hoursOn) rule.blockedHours = draft.hours;
  if (draft.limitOn) {
    const minutes = readMinutes(draft.minutes);
    const byDay = draft.byDayOn ? readByDay(draft.byDay) : {};
    if (minutes === null || byDay === null) return { problem: { kind: "badMinutes" } };
    rule.limit = { minutes, shared: draft.shared, ...(Object.keys(byDay).length > 0 && { byDay }) };
  }
  return { rule };
}

/** An empty day follows the ordinary limit. */
function readByDay(typed: Draft["byDay"]): Partial<Record<Weekday, number>> | null {
  const byDay: Partial<Record<Weekday, number>> = {};
  for (const day of WEEKDAYS) {
    const text = typed[day]?.trim();
    if (!text) continue;
    const minutes = readMinutes(text);
    if (minutes === null) return null;
    byDay[day] = minutes;
  }
  return byDay;
}

function readMinutes(text: string): number | null {
  const minutes = /^\d{1,4}$/.test(text.trim()) ? Number(text) : NaN;
  return minutes <= DAY_MINUTES ? minutes : null;
}
