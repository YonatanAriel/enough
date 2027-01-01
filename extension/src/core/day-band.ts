import { spansAround } from "./hours";
import { HOUR, localMoment, ownDay, type Span } from "./time";
import type { Facts } from "./decide";
import { pieceAt, piecesOf } from "./usage";

/** Positions are parts of the day, from 0 (the owner's day starts) to 1 (it ends). */
export interface DayBand {
  blocked: { from: number; to: number }[];
  used: { from: number; width: number; level: number }[];
  ticks: { at: number; minute: number }[];
  now: number;
}

export function dayBand(facts: Facts): DayBand {
  const day = ownDay(facts.now, facts.policy.dayStartMinute);
  const place = (moment: number) => (moment - day.start) / (day.end - day.start);
  return {
    blocked: joined(blockedSpans(facts, day)).map((span) => ({ from: place(span.start), to: place(span.end) })),
    used: piecesOf(facts.usage).flatMap(({ start, row }) => {
      const { end } = pieceAt(start, facts.policy.dayStartMinute);
      const seconds = Object.values(row).reduce((sum, value) => sum + value, 0);
      if (start < day.start || start >= day.end || seconds === 0) return [];
      return [{ from: place(start), width: place(day.start + end - start), level: Math.min(1, (seconds * 1000) / (end - start)) }];
    }),
    ticks: ticksIn(day).map((moment) => ({ at: place(moment), minute: new Date(moment).getHours() * 60 })),
    now: place(facts.now),
  };
}

function blockedSpans({ policy }: Facts, day: Span): Span[] {
  return policy.rules
    .filter((rule) => rule.enabled)
    .flatMap((rule) => spansAround(rule.blockedHours ?? [], day.start))
    .map((span) => ({ start: Math.max(span.start, day.start), end: Math.min(span.end, day.end) }))
    .filter((span) => span.start < span.end)
    .sort((a, b) => a.start - b.start);
}

function joined(spans: Span[]): Span[] {
  return spans.reduce<Span[]>((result, span) => {
    const last = result.at(-1);
    if (last && span.start <= last.end) last.end = Math.max(last.end, span.end);
    else result.push({ ...span });
    return result;
  }, []);
}

/** Half an hour label is this wide on the narrowest window. */
const EDGE = 1.75 * HOUR;

/** 00:00, 06:00, 12:00 and 18:00, leaving out the ones too close to an edge to be read. */
function ticksIn(day: Span): number[] {
  return [0, 6, 12, 18, 24, 30, 36, 42]
    .map((hour) => localMoment(day.start, 0, hour * 60))
    .filter((moment) => moment >= day.start + EDGE && moment <= day.end - EDGE);
}
