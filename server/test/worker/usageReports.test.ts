import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";
import { periodOf } from "../../src/reports/period.ts";
import { openSource } from "../../src/reports/source.ts";
import { todayReport } from "../../src/reports/today.ts";
import { usageReport, type Grouping } from "../../src/reports/usage.ts";
import { CHROME, INSTAGRAM } from "../sampleSync.ts";
import { at, NOW, saveHistory, type Use } from "./history.ts";
import { startServer, type TestServer } from "./testServer.ts";

let server: TestServer;
beforeAll(async () => void (server = await startServer()));
afterAll(() => server.stop());
beforeEach(() => server.empty());

const given = (uses: Use[], more?: object) => saveHistory(server.db, uses, more);

async function usage(by: Grouping, from: string, to: string, target: string | null = null, now = NOW) {
  const source = await openSource(server.db, now);
  return usageReport(source, periodOf(source, from, to), by, target);
}

describe("today", () => {
  it("starts at the owner's hour, and sites are part of the browser's time", async () => {
    await given(
      [
        ["2026-12-30T02:45:00+02:00", `app:${INSTAGRAM}`, 900],
        ["2026-12-30T03:00:00+02:00", `app:${INSTAGRAM}`, 600],
        ["2026-12-30T09:45:00+02:00", `app:${CHROME}`, 640],
        ["2026-12-30T09:45:00+02:00", "site:instagram.com", 610],
        ["2026-12-30T09:45:00+02:00", "section:INSTAGRAM_REELS", 20],
      ],
      { unlocks: [{ bucket: at("2026-12-30T09:45:00+02:00") / 900, count: 3 }] },
    );
    const { text, data } = await todayReport(await openSource(server.db, NOW));
    expect(data).toEqual({
      date: "2026-12-30",
      startedAt: "2026-12-30T03:00:00+02:00",
      endsAt: "2026-12-31T03:00:00+02:00",
      now: "2026-12-30T10:00:00+02:00",
      totalMinutes: 21,
      unlocks: 3,
      blocks: 0,
      apps: [
        { target: `app:${CHROME}`, name: "Chrome", minutes: 11 },
        { target: `app:${INSTAGRAM}`, name: "Instagram", minutes: 10 },
      ],
      sites: [{ target: "site:instagram.com", name: "instagram.com", minutes: 10 }],
      sections: [],
    });
    expect(text).toBe(
      'Today (2026-12-30, since 03:00): 21 min in apps, 3 unlocks, 0 blocks. Most: "Chrome" 11 min, "Instagram" 10 min.',
    );
  });
});

describe("usage", () => {
  it("by day gives late-night use to the day before, and marks a running day", async () => {
    await given([
      ["2026-12-28T23:00:00+02:00", `app:${INSTAGRAM}`, 600],
      ["2026-12-29T01:00:00+02:00", `app:${INSTAGRAM}`, 600],
      ["2026-12-29T12:00:00+02:00", `app:${CHROME}`, 300],
      ["2026-12-29T12:00:00+02:00", "site:a.example", 300],
    ]);
    const { data } = await usage("day", "2026-12-28", "2026-12-30");
    expect(data).toMatchObject({
      complete: false,
      totalMinutes: 25,
      days: [
        { date: "2026-12-28", minutes: 20 },
        { date: "2026-12-29", minutes: 5 },
        { date: "2026-12-30", minutes: 0 },
      ],
    });
    const only = await usage("day", "2026-12-28", "2026-12-29", "site:a.example");
    expect(only.data).toMatchObject({ complete: true, totalMinutes: 5, target: "site:a.example" });
  });

  it("by hour reads the clock on the wall, also on the day it goes back", async () => {
    const clockGoesBack = at("2026-10-25T20:00:00+02:00");
    await given([
      ["2026-10-24T09:00:00+03:00", `app:${CHROME}`, 600],
      ["2026-10-25T01:30:00+03:00", `app:${CHROME}`, 300],
      ["2026-10-25T01:30:00+02:00", `app:${CHROME}`, 300],
      ["2026-10-25T09:00:00+02:00", `app:${CHROME}`, 600],
    ]);
    const { data, text } = await usage("hour", "2026-10-24", "2026-10-25", null, clockGoesBack);
    const used = (data["hours"] as { hour: number; totalMinutes: number }[]).filter(
      ({ totalMinutes }) => totalMinutes > 0,
    );
    expect(used).toEqual([
      { hour: 1, totalMinutes: 10, minutesPerDay: 5 },
      { hour: 9, totalMinutes: 20, minutesPerDay: 10 },
    ]);
    expect(text).toContain("the busiest hour starts at 9:00, on average 10 min a day.");
  });

  it("by day has every minute of a day on which the clock changes, once", async () => {
    const start = at("2026-10-25T00:00:00+03:00");
    const quarters: Use[] = Array.from({ length: 100 }, (_, i) => [
      new Date((start + i * 900) * 1000).toISOString(),
      `app:${CHROME}`,
      900,
    ]);
    await given(quarters, { rules: { version: 1, dayStartMinute: 0 } });
    const { data } = await usage("day", "2026-10-24", "2026-10-26");
    expect((data["days"] as { minutes: number }[]).map(({ minutes }) => minutes)).toEqual([0, 25 * 60, 0]);
  });

  it("by target names apps and lists sites on their own", async () => {
    await given([
      ["2026-12-28T12:00:00+02:00", `app:${INSTAGRAM}`, 900],
      ["2026-12-29T12:00:00+02:00", `app:${INSTAGRAM}`, 900],
      ["2026-12-29T12:00:00+02:00", "app:com.example.nameless", 60],
    ]);
    const { data } = await usage("target", "2026-12-28", "2026-12-29");
    expect(data).toMatchObject({
      totalMinutes: 31,
      apps: [
        { name: "Instagram", minutes: 30 },
        { name: "com.example.nameless", minutes: 1 },
      ],
      sites: [],
    });
  });

  it("without dates covers seven days", async () => {
    await given([]);
    const source = await openSource(server.db, NOW);
    expect(periodOf(source)).toMatchObject({ from: "2026-12-24", to: "2026-12-30" });
    expect(periodOf(source, "2026-09-30", "2026-12-30").days).toHaveLength(92);
  });
});
