import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { Rule, RuleSet } from "../../src/core/types";
import { emptyRuleSet } from "../../src/core/types";
import { at, EVERY_DAY, used } from "../unit/helpers";
import { FakeChrome } from "./fake-chrome";

const SITE = "https://www.instagram.com/";
const BLOCKED = "chrome-extension://me/blocked.html#";
let fake: FakeChrome;

const limit = (minutes: number): Rule => ({ id: "l", name: "", enabled: true, sites: ["instagram.com"], limit: { minutes, shared: true } });
const evening: Rule = { id: "h", name: "", enabled: true, sites: ["instagram.com"], blockedHours: [{ days: EVERY_DAY, startMinute: 22 * 60, endMinute: 7 * 60 }] };
const rules = (list: Rule[], part: Partial<RuleSet> = {}) => ({ laptopRules: { ...emptyRuleSet(), rules: list, ...part } });

/** Lets everything that is already due happen. */
const settleDown = () => vi.advanceTimersByTimeAsync(5);
const pass = (minutes: number) => vi.advanceTimersByTimeAsync(minutes * 60_000);
const save = async (values: object) => {
  await fake.local.set(values as Record<string, unknown>);
  await settleDown();
};
const startWorker = async () => {
  vi.resetModules();
  await import("../../src/background/index");
  await settleDown();
};
const minutesUsed = () =>
  Object.values((fake.local.data.usage ?? {}) as Record<string, Record<string, number>>).reduce((sum, row) => sum + (row["instagram.com"] ?? 0), 0) / 60;

beforeEach(async () => {
  vi.useFakeTimers({ now: at("2027-01-03 12:00") });
  fake = new FakeChrome();
  vi.stubGlobal("chrome", fake.api);
  fake.access.add("*://*.instagram.com/*");
  await startWorker();
});
afterEach(async () => {
  fake.close();
  await settleDown();
  vi.useRealTimers();
  vi.unstubAllGlobals();
});

describe("blocked hours", () => {
  it("block an open tab on the minute, and open the site again in the morning", async () => {
    await save(rules([evening]));
    const tab = fake.open(`${SITE}p/1?a=b#c`);
    await pass(9 * 60 + 59);
    expect(tab.url).toBe(`${SITE}p/1?a=b#c`);
    await pass(1.01);
    expect(tab.url).toBe(`${BLOCKED}${SITE}p/1?a=b#c`);

    fake.loaded.length = 0;
    const second = fake.open("https://m.instagram.com/x");
    expect(second.url).toBe(`${BLOCKED}https://m.instagram.com/x`);
    expect(fake.loaded).toEqual([]);

    await pass(9 * 60);
    fake.go(second, SITE);
    await settleDown();
    expect(second.url).toBe(SITE);
  });

  it("warn one minute before, once, only on the site in front", async () => {
    await save({ ...rules([evening]), language: "en" });
    fake.open(SITE);
    await pass(9 * 60 + 58.9);
    expect(fake.pills).toEqual([]);
    await pass(0.2);
    expect(fake.pills).toEqual([{ tabId: 1, text: "instagram.com will be blocked in one minute" }]);
    await pass(0.5);
    expect(fake.pills).toHaveLength(1);
  });

  it("don't warn when the warning is switched off", async () => {
    await save({ ...rules([evening]), warn: false });
    fake.open(SITE);
    await pass(10 * 60 - 0.5);
    expect(fake.pills).toEqual([]);
  });
});

describe("daily limit", () => {
  it("runs out after exactly the allowed use, and starts again with the new day", async () => {
    await save(rules([limit(30)]));
    const tab = fake.open(SITE);
    await pass(29.9);
    expect(tab.url).toBe(SITE);
    await pass(0.2);
    expect(tab.url).toBe(BLOCKED + SITE);
    expect(minutesUsed()).toBeCloseTo(30, 1);
    await pass(12 * 60);
    fake.go(tab, SITE);
    await settleDown();
    expect(tab.url).toBe(SITE);
  });

  it("shows the minutes left in the toolbar", async () => {
    await save(rules([limit(30)]));
    const tab = fake.open(SITE);
    await pass(10);
    expect(Number(fake.badge.byTab.get(tab.id))).toBe(20);
  });

  it("counts only real use", async () => {
    await save(rules([limit(30)]));
    const tab = fake.open(SITE);
    await pass(2);
    const other = fake.open("https://example.com/");
    await pass(5);
    fake.activate(tab);
    fake.setFocus(false);
    await pass(5);
    fake.setFocus(true);
    fake.setIdle("idle");
    await pass(5);
    fake.setIdle("active");
    fake.setIdle("locked");
    await pass(5);
    await settleDown();
    expect(minutesUsed()).toBeCloseTo(2, 1);
    expect(other.url).toBe("https://example.com/");
  });

  it("counts a video that plays in another tab or while the owner only watches", async () => {
    await save(rules([limit(30)]));
    const video = fake.open(SITE);
    fake.setAudible(video, true);
    fake.setIdle("idle");
    await pass(3);
    fake.open("https://example.com/");
    fake.setFocus(false);
    await pass(3);
    expect(minutesUsed()).toBeCloseTo(6, 1);
  });

  it("counts a silent video that is being watched, for a quarter of an hour without a touch", async () => {
    await save(rules([limit(60)]));
    const video = fake.open(SITE);
    fake.playing.add(video.id);
    fake.setIdle("idle");
    await pass(10);
    expect(minutesUsed()).toBeCloseTo(10, 1);
    await pass(30);
    expect(minutesUsed()).toBeLessThan(14);
  });

  it("counts from a day that starts at any minute", async () => {
    vi.setSystemTime(at("2027-01-03 23:58"));
    await save(rules([limit(5)], { dayStartMinute: 7 }));
    const tab = fake.open("https://example.com/");
    await pass(9);
    fake.go(tab, SITE);
    await pass(4.8);
    expect(tab.url).toBe(SITE);
    await pass(0.3);
    expect(tab.url).toBe(BLOCKED + SITE);
  });

  it("does not count the time the computer slept", async () => {
    await save(rules([limit(30)]));
    fake.open(SITE);
    await pass(2);
    vi.setSystemTime(Date.now() + 5 * 3_600_000);
    await pass(1);
    expect(minutesUsed()).toBeLessThan(4);
  });

  it("does not block one day's use against the next when a page stays open past midnight", async () => {
    vi.setSystemTime(at("2027-01-03 23:50"));
    await save(rules([limit(30)]));
    const tab = fake.open(SITE);
    await pass(35);
    expect(tab.url).toBe(SITE);
    await pass(6);
    expect(tab.url).toBe(BLOCKED + SITE);
  });

  it("keeps counting when the worker is stopped in between", async () => {
    await save(rules([limit(30)]));
    const tab = fake.open(SITE);
    for (let round = 0; round < 6; round++) {
      await pass(4.9);
      fake.stopWorker();
      await startWorker();
    }
    await pass(1);
    expect(tab.url).toBe(BLOCKED + SITE);
    expect(minutesUsed()).toBeCloseTo(30, 0);
  });
});

describe("pages that don't cooperate", () => {
  it("can't stop the blocking by never saying whether a video plays", async () => {
    fake.inject = () => new Promise(() => undefined);
    await save(rules([evening]));
    const tab = fake.open(SITE);
    fake.setIdle("idle");
    await pass(10 * 60 + 1);
    expect(tab.url).toBe(BLOCKED + SITE);
  });

  it("can't stop the blocking by never answering the warning", async () => {
    fake.inject = () => new Promise(() => undefined);
    await save(rules([limit(5)]));
    const tab = fake.open(SITE);
    await pass(6);
    expect(fake.pills).toHaveLength(1);
    expect(tab.url).toBe(BLOCKED + SITE);
    await save({ on: false });
    expect(fake.netRules).toEqual([]);
  });

  it("are asked to leave once, and again when the owner chose to stay", async () => {
    await save(rules([limit(5)]));
    const tab = fake.open(SITE);
    fake.holding.add(tab.id);
    await pass(5.5);
    expect(tab.pendingUrl).toBe(BLOCKED + SITE);
    delete tab.pendingUrl;
    fake.holding.clear();
    await pass(0.5);
    expect(tab.url).toBe(BLOCKED + SITE);
  });
});

describe("ways around", () => {
  beforeEach(() => save(rules([limit(0)])));

  it("catches a page brought back by Back, or shown without a request", async () => {
    const tab = fake.open("https://example.com/");
    fake.show(tab, SITE);
    await settleDown();
    expect(tab.url).toBe(BLOCKED + SITE);
  });
  it("catches the trailing dot", async () => {
    const tab = fake.open("https://instagram.com./");
    await settleDown();
    expect(tab.url).toBe(`${BLOCKED}https://instagram.com./`);
  });
  it("catches a page that the site builds by itself, without an address of its own", async () => {
    const tab = fake.open("https://example.com/");
    fake.show(tab, "blob:https://www.instagram.com/0b1c");
    await settleDown();
    expect(tab.url).toBe(BLOCKED + SITE);
  });
  it("leaves look-alikes alone", async () => {
    const tab = fake.open("https://notinstagram.com/");
    await settleDown();
    expect(tab.url).toBe("https://notinstagram.com/");
  });
  it("uses a clean tab in a private window, where Chrome shows no extension pages", async () => {
    const tab = fake.open("https://example.com/", { incognito: true });
    fake.show(tab, SITE);
    await settleDown();
    expect(tab.url).toBe("chrome://newtab/");
  });
  it("leaves a sleeping tab asleep; Chrome blocks it when it wakes", async () => {
    const tab = fake.open("https://example.com/", { active: false, discarded: true });
    tab.url = SITE;
    await pass(1);
    expect(tab.url).toBe(SITE);
    fake.go(tab, SITE);
    expect(tab.url).toBe(BLOCKED + SITE);
  });
});

it("blocks Reels inside a page that never reloads, and leaves a single Reel open", async () => {
  await save(rules([], { sections: ["INSTAGRAM_REELS"] }));
  const tab = fake.open(SITE);
  fake.show(tab, `${SITE}reel/abc/`);
  await settleDown();
  expect(tab.url).toBe(`${SITE}reel/abc/`);
  fake.show(tab, `${SITE}reels/def/`);
  await settleDown();
  expect(tab.url).toBe(`${BLOCKED}${SITE}reels/def/`);
  expect(fake.open(`${SITE}reels/`).url).toBe(`${BLOCKED}${SITE}reels/`);
});

describe("the off switch", () => {
  it("stops blocking, counting and every alarm, also after a restart, until it is turned on", async () => {
    await save(rules([limit(0)]));
    await save({ on: false });
    const tab = fake.open(SITE);
    await pass(30);
    expect(tab.url).toBe(SITE);
    expect(minutesUsed()).toBe(0);
    expect(fake.netRules).toEqual([]);
    expect(fake.badge).toMatchObject({ text: "כבוי", icon: "icons/off-16.png" });
    expect(vi.getTimerCount()).toBe(0);

    fake.close();
    await startWorker();
    fake.startup();
    await settleDown();
    const later = fake.open(SITE);
    await settleDown();
    expect(later.url).toBe(SITE);
    await save({ on: true });
    expect(later.url).toBe(BLOCKED + SITE);
  });
});

it("deletes old use while it is off too", async () => {
  await save({ on: false, usage: used("2027-01-03 10:00", "instagram.com", 5) });
  await pass(24 * 60);
  expect(minutesUsed()).toBe(5);
  await pass(24 * 60);
  expect(minutesUsed()).toBe(0);
});

it("shows in the toolbar when blocking fails", async () => {
  vi.spyOn(console, "error").mockImplementation(() => undefined);
  await save({ laptopRules: { ...emptyRuleSet(), rules: "broken" } });
  expect(fake.badge.text).toBe("!");
});

it("falls back to an ordinary value where a saved one is missing", async () => {
  fake.local.data.usage = null;
  await save(rules([limit(0)]));
  expect(fake.open(SITE).url).toBe(BLOCKED + SITE);
});

it("keeps saved values away from code inside web pages", () => expect(fake.local.openTo).toBe("TRUSTED_CONTEXTS"));

describe("restart", () => {
  it("still blocks before the extension has even started", async () => {
    await save(rules([limit(0)]));
    fake.close();
    expect(fake.open(SITE).url).toBe(BLOCKED + SITE);
  });
  it("clears last night's block in the morning", async () => {
    vi.setSystemTime(at("2027-01-03 23:00"));
    await save(rules([evening]));
    fake.close();
    vi.setSystemTime(at("2027-01-04 09:00"));
    await startWorker();
    fake.startup();
    await settleDown();
    expect(fake.open(SITE).url).toBe(SITE);
  });
  it("opens the settings page once, after installing", async () => {
    fake.install();
    await settleDown();
    expect(fake.tabs.map((tab) => tab.url)).toEqual(["chrome-extension://me/options.html"]);
  });
});

describe("access", () => {
  it("is asked for when missing, and the toolbar says so", async () => {
    fake.access.clear();
    await save(rules([limit(0)]));
    expect(fake.badge.text).toBe("!");
    const tab = fake.open(SITE);
    await fake.api.permissions.request({ origins: ["*://*.instagram.com/*"] });
    await settleDown();
    expect(fake.badge.text).toBe("");
    expect(tab.url).toBe(BLOCKED + SITE);
  });
  it("isn't asked for while the rule is off", async () => {
    fake.access.clear();
    await save(rules([{ ...limit(0), enabled: false }]));
    expect(fake.badge.text).toBe("");
  });
  it("stays when the owner allowed every site in Chrome's own settings", async () => {
    fake.access.clear();
    fake.access.add("*://*/*");
    await save(rules([limit(0)]));
    await fake.api.runtime.sendMessage("returnUnusedAccess");
    expect(fake.badge.text).toBe("");
    expect(fake.open(SITE).url).toBe(BLOCKED + SITE);
  });
  it("stays for a site that only a wider one covers, and goes when nothing needs it", async () => {
    fake.access.clear();
    fake.access.add("*://*.google.com/*");
    await save(rules([{ ...limit(0), sites: ["mail.google.com"] }]));
    await fake.api.runtime.sendMessage("returnUnusedAccess");
    expect([...fake.access]).toEqual(["*://*.google.com/*"]);
    await save(rules([]));
    await fake.api.runtime.sendMessage("returnUnusedAccess");
    expect([...fake.access]).toEqual([]);
  });
  it("is given back when no rule needs it, but not while the phone is only paused", async () => {
    fake.access.add("*://*.facebook.com/*").add("*://*.old.example/*").add("https://server.example/*");
    const phoneRules = { ...emptyRuleSet(), paused: true, rules: [{ ...limit(0), sites: ["facebook.com"] }] };
    await save({ ...rules([limit(0)]), phone: { address: "https://server.example", rules: phoneRules, checkedAt: 0, problem: null } });
    await fake.api.runtime.sendMessage("returnUnusedAccess");
    expect([...fake.access].sort()).toEqual(["*://*.facebook.com/*", "*://*.instagram.com/*", "https://server.example/*"]);
  });
});

describe("the phone's rules", () => {
  const phone = { address: "https://server.example", rules: null, checkedAt: null, problem: null };
  const respond = (answer: () => Response) => vi.stubGlobal("fetch", vi.fn(async () => answer()));

  it("arrive by themselves every five minutes, and the last good ones stay when the server fails", async () => {
    respond(() => Response.json({ ...emptyRuleSet(), rules: [limit(0)] }));
    await save({ phone, phoneKey: "k" });
    await pass(5.1);
    expect(fake.open(SITE).url).toBe(BLOCKED + SITE);

    respond(() => new Response("", { status: 500 }));
    await pass(5.1);
    expect(fake.local.data.phone).toMatchObject({ problem: "unreachable", rules: { rules: [{ id: "l" }] } });
    expect(fake.open(SITE).url).toBe(BLOCKED + SITE);
  });

  it("give back access to a site that the phone dropped", async () => {
    fake.access.add("https://server.example/*").add("*://*.facebook.com/*");
    respond(() => Response.json({ ...emptyRuleSet(), rules: [limit(0)] }));
    await save({ phone: { ...phone, rules: { ...emptyRuleSet(), rules: [{ ...limit(0), sites: ["facebook.com"] }] } }, phoneKey: "k" });
    await pass(5.1);
    expect([...fake.access].sort()).toEqual(["*://*.instagram.com/*", "https://server.example/*"]);
  });

  it("don't come back when the owner disconnects during a check", async () => {
    let finish = () => {};
    vi.stubGlobal("fetch", () => new Promise((done) => (finish = () => done(Response.json({ ...emptyRuleSet(), rules: [limit(0)] })))));
    await save({ phone, phoneKey: "k" });
    const check = fake.api.runtime.sendMessage("sync");
    await settleDown();
    await save({ phone: null, phoneKey: null });
    finish();
    await check;
    expect(fake.local.data.phone).toBeNull();
  });
});

it("forgets use after two days", async () => {
  await save({ ...rules([limit(30)]), usage: { ...used("2026-12-31 10:00", "instagram.com", 5), ...used("2027-01-03 10:00", "instagram.com", 5) } });
  await settleDown();
  expect(minutesUsed()).toBe(5);
});

it("ignores messages that aren't its own", async () => {
  await save(rules([limit(0)]));
  const answers = (fake.api.runtime.onMessage as any).emit("returnUnusedAccess", { id: "someone-else" }, () => undefined);
  expect(answers).toEqual([false]);
});
