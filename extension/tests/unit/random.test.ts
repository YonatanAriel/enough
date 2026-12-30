import { expect, it } from "vitest";
import { blockedSites, blockOf } from "../../src/core/decide";
import { ruleStatus } from "../../src/core/status";
import { nextClockChange } from "../../src/core/ahead";
import { WEEKDAYS, type PolicyRule } from "../../src/core/types";
import { at, facts, rule } from "./helpers";

/** The same numbers on every run, so a failure can be repeated. */
function numbers(seed: number) {
  return (below: number) => {
    seed = (seed * 1_103_515_245 + 12_345) % 2_147_483_648;
    return Math.floor((seed / 2_147_483_648) * below);
  };
}

/** The plain reading of the format, minute by minute, without any of the shortcuts in the real code. */
function plainlyBlocked(rules: PolicyRule[], moment: number): boolean {
  const date = new Date(moment);
  const minute = date.getHours() * 60 + date.getMinutes();
  const today = WEEKDAYS[date.getDay()]!;
  const yesterday = WEEKDAYS[(date.getDay() + 6) % 7]!;
  return rules.some((one) =>
    one.blockedHours!.some(({ days, startMinute: start, endMinute: end }) =>
      end > start
        ? days.includes(today) && minute >= start && minute < end
        : (days.includes(today) && minute >= start) || (days.includes(yesterday) && minute < end),
    ),
  );
}

it("agrees with a minute-by-minute reading for random rules", () => {
  const next = numbers(7);
  for (let round = 0; round < 150; round++) {
    const rules = Array.from({ length: 1 + next(3) }, (_, id) =>
      rule({
        id: String(id),
        blockedHours: [{ days: WEEKDAYS.filter(() => next(2) === 1), startMinute: next(96) * 15, endMinute: next(96) * 15 }],
      }),
    );
    const start = at("2027-01-03 00:00") + next(7 * 1440) * 60_000;
    const now = { ...facts("2027-01-03 00:00", rules), now: start };
    const block = blockOf({ host: "example.com", path: "/" }, now);
    expect(block !== null).toBe(plainlyBlocked(rules, start));

    if (block?.kind === "hours" && block.until !== null) {
      for (let moment = start; moment < block.until; moment += 60_000) expect(plainlyBlocked(rules, moment)).toBe(true);
      expect(plainlyBlocked(rules, block.until)).toBe(false);
    }
    if (!block) {
      const change = nextClockChange(now) ?? start + 60_000;
      for (let moment = start; moment < change; moment += 60_000) expect(plainlyBlocked(rules, moment)).toBe(false);
    }
  }
});

it("decides quickly for the largest rules it accepts", () => {
  const rules = Array.from({ length: 50 }, (_, id) =>
    rule({
      id: String(id),
      sites: ["example.com", ...Array.from({ length: 19 }, (_, site) => `a${site}.r${id}.com`)],
      limit: { minutes: 30, shared: true },
      blockedHours: Array.from({ length: 14 }, (_, hour) => ({ days: [...WEEKDAYS], startMinute: (id * 14 + hour) * 2, endMinute: ((id * 14 + hour) * 2 + 3) % 1440 })),
    }),
  );
  const now = facts("2027-01-03 00:01", rules);
  const start = performance.now();
  blockOf({ host: "example.com", path: "/" }, now);
  blockedSites(now);
  nextClockChange(now);
  for (const one of rules) ruleStatus(one, now);
  expect(performance.now() - start).toBeLessThan(1_500);
});
