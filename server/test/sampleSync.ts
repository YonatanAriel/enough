import { BUCKET_SECONDS } from "../src/time/bucket.ts";

export const INSTAGRAM = "com.instagram.android";
export const CHROME = "com.android.chrome";

export const nowSeconds = () => Math.floor(Date.now() / 1000);

export const currentBucket = () => Math.floor(nowSeconds() / BUCKET_SECONDS);

export function sampleRules() {
  return {
    version: 1,
    updatedAt: "2026-12-30T01:00:00Z",
    dayStartMinute: 180,
    paused: false,
    sections: ["INSTAGRAM_REELS"],
    rules: [
      {
        id: "b1f0-evening",
        name: "ערב",
        enabled: true,
        apps: [INSTAGRAM],
        sites: ["news.example"],
        includeCompanionSites: true,
        limit: { minutes: 30, byDay: { FRIDAY: 45 }, shared: true },
        blockedHours: [{ days: ["SUNDAY", "MONDAY"], startMinute: 1320, endMinute: 420 }],
      },
    ],
  };
}

export function sampleSync() {
  const bucket = currentBucket();
  return {
    version: 1,
    timeZone: "Asia/Jerusalem",
    rules: sampleRules(),
    health: { guard: "RUNNING", lastSeen: nowSeconds() },
    usage: [
      { bucket, target: `app:${INSTAGRAM}`, seconds: 412 },
      { bucket, target: `app:${CHROME}`, seconds: 300 },
      { bucket, target: "site:instagram.com", seconds: 120 },
    ],
    unlocks: [{ bucket, count: 4 }],
    blocks: [{ at: nowSeconds() - 5, target: `app:${INSTAGRAM}`, reason: "DAILY_LIMIT" }],
    appNames: { [INSTAGRAM]: "Instagram", [CHROME]: "Chrome" },
  };
}
