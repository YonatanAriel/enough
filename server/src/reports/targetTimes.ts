import { bucketAt } from "../time/bucket.ts";
import { quoted } from "../text/readableName.ts";
import type { DayWindow } from "../time/ownerDays.ts";
import { spoken, toMinutes } from "./duration.ts";
import { JOIN_APP_NAMES, TARGET_NAME, withReadableName } from "./targetNames.ts";

const MAX_LISTED = 40;
const KINDS = { apps: "app:", sites: "site:", sections: "section:" } as const;

/** Time for one app, website or section. */
export interface TargetTime {
  target: string;
  name: string;
  seconds: number;
}

type Span = Pick<DayWindow, "start" | "end">;

/** Time per target in one stretch of time, the longest first. */
export async function targetTimes(db: D1Database, { start, end }: Span): Promise<TargetTime[]> {
  const { results } = await db
    .prepare(
      `
      SELECT target, ${TARGET_NAME}, sum(seconds) AS seconds
      FROM usage ${JOIN_APP_NAMES}
      WHERE bucket >= ? AND bucket < ?
      GROUP BY target
      ORDER BY seconds DESC, target`,
    )
    .bind(bucketAt(start), bucketAt(end))
    .all<TargetTime>();
  return results.map(withReadableName);
}

/** Time in apps. A website is part of its browser's time, so sites are not added on top. */
export function totalSeconds(times: TargetTime[]): number {
  return ofKind(times, KINDS.apps).reduce((sum, { seconds }) => sum + seconds, 0);
}

export function listByKind(times: TargetTime[]) {
  const list = (prefix: string) =>
    ofKind(times, prefix)
      .filter(({ seconds }) => toMinutes(seconds) > 0)
      .slice(0, MAX_LISTED)
      .map(({ target, name, seconds }) => ({ target, name, minutes: toMinutes(seconds) }));
  return { apps: list(KINDS.apps), sites: list(KINDS.sites), sections: list(KINDS.sections) };
}

/** Such as `"Instagram" 41 min, "Chrome" 20 min`. */
export function describeTop(times: TargetTime[], kind: keyof typeof KINDS, count = 5): string {
  return ofKind(times, KINDS[kind])
    .slice(0, count)
    .map(({ name, seconds }) => `${quoted(name)} ${spoken(seconds)}`)
    .join(", ");
}

function ofKind(times: TargetTime[], prefix: string): TargetTime[] {
  return times.filter(({ target }) => target.startsWith(prefix));
}
