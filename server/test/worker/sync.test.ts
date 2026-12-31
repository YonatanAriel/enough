import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";
import { currentBucket, INSTAGRAM, nowSeconds, sampleSync } from "../sampleSync.ts";
import { asJson, startServer, type TestServer } from "./testServer.ts";

let server: TestServer;
beforeAll(async () => void (server = await startServer()));
afterAll(() => server.stop());
beforeEach(() => server.empty());

const post = (body: unknown, key: string | null = server.keys.phone) =>
  server.send("/v1/sync", asJson("POST", key, body));
const rows = async (sql: string) => (await server.db.prepare(sql).all()).results;
const count = async (table: string) => (await rows(`SELECT count(*) AS n FROM ${table}`))[0]?.["n"];

describe("a sync", () => {
  it("saves everything it holds", async () => {
    const response = await post(sampleSync());
    expect(response.status).toBe(200);
    expect(await response.json()).toEqual({ ok: true, ignored: 0 });
    expect(await count("usage")).toBe(3);
    expect(await count("unlocks")).toBe(1);
    expect(await count("blocks")).toBe(1);
    expect(await rows("SELECT label FROM app_names ORDER BY label")).toEqual([
      { label: "Chrome" },
      { label: "Instagram" },
    ]);
    expect(await rows("SELECT time_zone, guard FROM phone")).toEqual([
      { time_zone: "Asia/Jerusalem", guard: "RUNNING" },
    ]);
  });

  it("changes nothing when it is sent again", async () => {
    const sync = sampleSync();
    for (let i = 0; i < 3; i++) expect((await post(sync)).status).toBe(200);
    expect(await count("usage")).toBe(3);
    expect(await rows("SELECT count FROM unlocks")).toEqual([{ count: 4 }]);
    expect(await count("blocks")).toBe(1);
  });

  it("replaces the seconds of a bucket it already knows", async () => {
    const bucket = currentBucket();
    const target = `app:${INSTAGRAM}`;
    for (const seconds of [100, 500, 200]) {
      await post({ version: 1, timeZone: "UTC", usage: [{ bucket, target, seconds }] });
    }
    expect(await rows("SELECT seconds FROM usage")).toEqual([{ seconds: 200 }]);
  });

  it("keeps the rules and the health when they are left out", async () => {
    await post(sampleSync());
    await post({ version: 1, timeZone: "Europe/Helsinki" });
    const [phone] = await rows("SELECT * FROM phone");
    expect(phone).toMatchObject({ time_zone: "Europe/Helsinki", guard: "RUNNING" });
    expect(JSON.parse(String(phone?.["rules"]))).toMatchObject({ dayStartMinute: 180 });
  });

  it("keeps newer rules when an older copy arrives late, and takes the rest of it", async () => {
    const send = (updatedAt: string, dayStartMinute: number, timeZone = "UTC", lastSeen = nowSeconds()) =>
      post({
        version: 1,
        timeZone,
        rules: { version: 1, updatedAt, dayStartMinute },
        health: { guard: "RUNNING", lastSeen },
      });
    const saved = async () => {
      const [phone] = await rows("SELECT time_zone, rules FROM phone");
      return [phone?.["time_zone"], JSON.parse(String(phone?.["rules"])).dayStartMinute];
    };
    await send("2026-12-01T10:00:00Z", 60);
    await send("2026-12-01T09:00:00Z", 120, "Europe/Helsinki");
    expect(await saved()).toEqual(["Europe/Helsinki", 60]);
    await send("2026-11-30T10:00:00Z", 180, "UTC", nowSeconds() - 86_400);
    expect(await saved()).toEqual(["UTC", 180]);
  });

  it("ignores history that is too old or from the future, and says how much", async () => {
    const usage = [currentBucket() - 401 * 96, currentBucket() + 2 * 96, currentBucket()].map((bucket) => ({
      bucket,
      target: "site:news.example",
      seconds: 60,
    }));
    const blocks = [{ at: nowSeconds() - 401 * 86_400, target: "site:news.example", reason: "BLOCKED_HOURS" }];
    const response = await post({ version: 1, timeZone: "UTC", usage, blocks });
    expect(await response.json()).toEqual({ ok: true, ignored: 3 });
    expect(await count("usage")).toBe(1);
  });

  it("takes the largest lists it allows", async () => {
    const usage = Array.from({ length: 1000 }, (_, i) => ({
      bucket: currentBucket() - i,
      target: "site:a.example",
      seconds: 900,
    }));
    expect((await post({ version: 1, timeZone: "UTC", usage })).status).toBe(200);
    expect(await count("usage")).toBe(1000);
  });

  it("treats text that looks like SQL as text", async () => {
    const label = "'); DROP TABLE usage; --";
    const response = await post({ ...sampleSync(), appNames: { [INSTAGRAM]: label } });
    expect(response.status).toBe(200);
    expect(await rows("SELECT label FROM app_names")).toEqual([{ label }]);
    expect(await count("usage")).toBe(3);

    const attack = { bucket: currentBucket(), target: "app:x' OR '1'='1", seconds: 1 };
    expect((await post({ version: 1, timeZone: "UTC", usage: [attack] })).status).toBe(400);
  });
});

describe("a sync is refused", () => {
  it("without a key, with a wrong key, and with the extension's key", async () => {
    expect((await post(sampleSync(), null)).status).toBe(401);
    expect((await post(sampleSync(), `${server.keys.phone.slice(0, -1)}!`)).status).toBe(401);
    expect((await post(sampleSync(), "a-wrong-key-that-is-long-enough")).status).toBe(401);
    expect((await post(sampleSync(), server.keys.extension)).status).toBe(403);
    expect((await post(sampleSync(), server.keys.owner)).status).toBe(401);
    expect(await count("usage")).toBe(0);
  });

  it("when the hash is sent instead of the key", async () => {
    expect((await post(sampleSync(), server.keys.hashes.PHONE_KEY_HASH)).status).toBe(401);
  });

  it("when it is too large, with and without Content-Length", async () => {
    const body = `{"version":1,"timeZone":"UTC","x":"${"a".repeat(300_000)}"}`;
    expect((await post(body)).status).toBe(413);
    const stream = new Blob([body]).stream();
    const init = { ...asJson("POST", server.keys.phone), body: stream, duplex: "half" } as RequestInit;
    expect((await server.send("/v1/sync", init)).status).toBe(413);
  });

  it("when it isn't JSON, isn't UTF-8 or isn't sent as JSON", async () => {
    expect((await post("{")).status).toBe(400);
    const init = asJson("POST", server.keys.phone);
    expect((await server.send("/v1/sync", { ...init, body: new Uint8Array([0x22, 0xff, 0x22]) })).status).toBe(400);
    const headers = { Authorization: `Bearer ${server.keys.phone}`, "Content-Type": "text/plain" };
    expect((await server.send("/v1/sync", { method: "POST", headers, body: "{}" })).status).toBe(415);
  });

  it("whole, when one row is wrong", async () => {
    const sync = sampleSync();
    sync.usage.push({ bucket: 1, target: "site:a.example", seconds: 901 });
    const response = await post(sync);
    expect(response.status).toBe(400);
    expect(await response.json()).toEqual({
      error: "invalid_body",
      error_description: "usage[3].seconds: must be a whole number from 0 to 900",
    });
    expect(await count("usage")).toBe(0);
  });
});

describe("wiping", () => {
  it("removes everything, for the phone only", async () => {
    await post(sampleSync());
    expect((await server.send("/v1/data", asJson("DELETE", server.keys.extension))).status).toBe(403);
    expect(await count("usage")).toBe(3);
    expect((await server.send("/v1/data", asJson("DELETE", server.keys.phone))).status).toBe(200);
    for (const table of ["usage", "unlocks", "blocks", "app_names", "phone"]) expect(await count(table)).toBe(0);
  });
});

describe("the nightly cleaning", () => {
  it("drops history older than 400 days and keeps the rest", async () => {
    await post(sampleSync());
    await server.runNightlyCleaning(new Date(Date.now() + 399 * 86_400_000));
    expect(await count("usage")).toBe(3);
    await server.runNightlyCleaning(new Date(Date.now() + 401 * 86_400_000));
    expect([await count("usage"), await count("unlocks"), await count("blocks")]).toEqual([0, 0, 0]);
    expect(await count("phone")).toBe(1);
  });

  it("drops the name of an app with its last use and its last block", async () => {
    const [bucket, target] = [currentBucket(), "app:com.old"];
    const appNames = { "com.used": "Used", "com.blocked": "Blocked", "com.old": "Old" };
    await post({
      version: 1,
      timeZone: "UTC",
      usage: [
        { bucket, target: "app:com.used", seconds: 60 },
        { bucket: bucket - 30 * 96, target, seconds: 60 },
      ],
      blocks: [
        { at: nowSeconds(), target: "app:com.blocked", reason: "DAILY_LIMIT" },
        { at: nowSeconds() - 20 * 86_400, target, reason: "DAILY_LIMIT" },
      ],
      appNames,
    });
    const namesAfter = async (days: number) => {
      await server.runNightlyCleaning(new Date(Date.now() + days * 86_400_000));
      return (await rows("SELECT label FROM app_names ORDER BY label")).map(({ label }) => label);
    };
    expect(await namesAfter(0)).toEqual(["Blocked", "Old", "Used"]);
    expect(await namesAfter(375)).toEqual(["Blocked", "Old", "Used"]);
    expect(await namesAfter(385)).toEqual(["Blocked", "Used"]);
    expect(await namesAfter(401)).toEqual([]);
  });
});
