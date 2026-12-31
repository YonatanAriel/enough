import { quoted } from "../text/readableName.ts";
import type { Period } from "./period.ts";
import type { Report, Source } from "./report.ts";
import { JOIN_APP_NAMES, TARGET_NAME, withReadableName } from "./targetNames.ts";

const MAX_LISTED = 50;

interface BlockCount {
  target: string;
  name: string;
  reason: string;
  count: number;
}
interface Block {
  at: number;
  target: string;
  name: string;
  reason: string;
}

/** How often something was blocked, and the latest times it happened. */
export async function blocksReport({ db, days }: Source, { from, to, span }: Period): Promise<Report> {
  const [{ results: counts }, { results: latest }] = await Promise.all([
    db.prepare(COUNTS).bind(span.start, span.end).all<BlockCount>(),
    db.prepare(LATEST).bind(span.start, span.end, MAX_LISTED).all<Block>(),
  ]);
  const byTarget = counts.map(withReadableName);
  const total = byTarget.reduce((sum, { count }) => sum + count, 0);
  const top = byTarget
    .slice(0, 5)
    .map(({ name, count }) => `${quoted(name)} ${count}`)
    .join(", ");
  return {
    text: `${from} to ${to}: ${total} blocks.${top === "" ? "" : ` Most: ${top}.`}`,
    data: {
      from,
      to,
      total,
      byTarget,
      latest: latest.map(withReadableName).map(({ at, ...block }) => ({ at: days.zone.toIso(at), ...block })),
    },
  };
}

const NAMED_BLOCKS = `
  blocks ${JOIN_APP_NAMES}
  WHERE at >= ? AND at < ?`;

const COUNTS = `
  SELECT target, ${TARGET_NAME}, reason, count(*) AS count
  FROM ${NAMED_BLOCKS}
  GROUP BY target, reason
  ORDER BY count DESC, target
  LIMIT 100`;

const LATEST = `SELECT at, target, ${TARGET_NAME}, reason FROM ${NAMED_BLOCKS} ORDER BY at DESC LIMIT ?`;
