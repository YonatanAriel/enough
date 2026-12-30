import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";
import { blocksReport } from "../../src/reports/blocks.ts";
import { healthReport } from "../../src/reports/health.ts";
import { periodOf } from "../../src/reports/period.ts";
import { rulesReport } from "../../src/reports/rules.ts";
import { openSource } from "../../src/reports/source.ts";
import { weeksReport } from "../../src/reports/weeks.ts";
import { CHROME, INSTAGRAM } from "../sampleSync.ts";
import { at, NOW, saveHistory, type Use } from "./history.ts";
import { startServer, type TestServer } from "./testServer.ts";

let server: TestServer;
beforeAll(async () => void (server = await startServer()));
afterAll(() => server.stop());
beforeEach(() => server.empty());

const given = (uses: Use[], more?: object) => saveHistory(server.db, uses, more);

describe("two weeks", () => {
  it("are both complete, and changes come with the largest first", async () => {
    await given([
      ["2026-12-20T12:00:00+02:00", `app:${INSTAGRAM}`, 900],
      ["2026-12-20T12:15:00+02:00", `app:${INSTAGRAM}`, 900],
      ["2026-12-21T12:00:00+02:00", `app:${CHROME}`, 600],
      ["2026-12-28T12:00:00+02:00", `app:${CHROME}`, 900],
      ["2026-12-28T12:15:00+02:00", `app:${CHROME}`, 300],
      ["2026-12-30T09:00:00+02:00", `app:${CHROME}`, 900],
    ]);
    const { text, data } = await weeksReport(await openSource(server.db, NOW));
    expect(data).toMatchObject({
      week: { from: "2026-12-23", to: "2026-12-29", totalMinutes: 20, daysWithUse: 1 },
      before: { from: "2026-12-16", to: "2026-12-22", totalMinutes: 40, daysWithUse: 2 },
      changePercent: -50,
      changes: [
        { name: "Instagram", minutes: 0, minutesBefore: 30, change: -30 },
        { name: "Chrome", minutes: 20, minutesBefore: 10, change: 10 },
      ],
    });
    expect(text).toContain("50% less time.");
    expect(text).toContain("use on only 1 of 7 days");
  });

  it("aren't compared when there was nothing before", async () => {
    await given([["2026-12-28T12:00:00+02:00", `app:${CHROME}`, 900]]);
    const { text, data } = await weeksReport(await openSource(server.db, NOW));
    expect(data["changePercent"]).toBeNull();
    expect(text).toContain("nothing to compare with");
  });
});

describe("the rest", () => {
  it("counts blocks per target and lists the latest", async () => {
    const block = (iso: string, target: string) => ({ at: at(iso), target, reason: "DAILY_LIMIT" });
    await given([], {
      blocks: [
        block("2026-12-29T12:00:00+02:00", `app:${INSTAGRAM}`),
        block("2026-12-29T13:00:00+02:00", `app:${INSTAGRAM}`),
        block("2026-12-30T01:00:00+02:00", "site:a.example"),
        block("2026-12-30T04:00:00+02:00", "site:a.example"),
      ],
    });
    const source = await openSource(server.db, NOW);
    const { text, data } = await blocksReport(source, periodOf(source, "2026-12-29", "2026-12-29"));
    expect(text).toBe('2026-12-29 to 2026-12-29: 3 blocks. Most: "Instagram" 2, "a.example" 1.');
    expect((data["latest"] as object[])[0]).toEqual({
      at: "2026-12-30T01:00:00+02:00",
      target: "site:a.example",
      name: "a.example",
      reason: "DAILY_LIMIT",
    });
  });

  it("describes the rules in words", async () => {
    await given([]);
    expect(rulesReport(await openSource(server.db, NOW)).text).toBe(
      [
        "Number of rules: 1. A new day starts at 03:00.",
        '- "ערב": "com.instagram.android", "news.example"; 30 min a day, FRIDAY 45 shared by all; blocked 22:00-07:00 on SUNDAY, MONDAY',
        "Switched off sections: INSTAGRAM_REELS.",
      ].join("\n"),
    );
  });

  it("tells how blocking is doing and how old that news is", async () => {
    await given([], { health: { guard: "STOPPED", lastSeen: NOW - 60 } });
    const { text, data } = healthReport(await openSource(server.db, NOW + 1800));
    expect(text).toBe(
      "Blocking should be running, but it stopped. " +
        "The phone last synced 30 minutes ago; what happened since then isn't known here.",
    );
    expect(data).toEqual({ guard: "STOPPED", guardLastSeen: "2026-12-30T09:59:00+02:00", minutesSinceSync: 30 });
  });
});
