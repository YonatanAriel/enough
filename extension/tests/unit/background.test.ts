import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { settle } from "../../src/background/counter";
import { netRules, sectionPattern } from "../../src/background/net-rules";
import { oneAtATime } from "../../src/background/one-at-a-time";
import { warningDue } from "../../src/background/warning";
import { SECTIONS } from "../../src/core/sections";
import { fetchRules } from "../../src/phone/fetch-rules";
import { parseServerAddress } from "../../src/phone/server-address";
import { covers, patternFor, serverPattern, sitesOf } from "../../src/storage/access";
import { facts, rule } from "./helpers";

beforeAll(() => {
  vi.stubGlobal("chrome", { runtime: { getURL: (path: string) => `chrome-extension://me/${path}` } });
});

describe("settle", () => {
  const counting = (since: number) => ({ sites: ["a.com"], since, front: null });
  const total = (usage: object) => Object.values(usage).reduce((sum, row) => sum + row["a.com"], 0);
  it("adds the time that passed", () => expect(total(settle({}, counting(0), 30_000, 0))).toBe(30));
  it("does not count a night's sleep", () => expect(total(settle({}, counting(0), 8 * 3_600_000, 0))).toBe(30));
  it("ignores a clock that was set back", () => expect(settle({}, counting(5000), 0, 0)).toEqual({}));
  it("adds nothing when nothing was in use", () => expect(settle({}, null, 5000, 0)).toEqual({}));
});

describe("oneAtATime", () => {
  it("never overlaps, shares one more run, and survives a failure", async () => {
    let active = 0;
    let runs = 0;
    const run = oneAtATime(async () => {
      expect(++active).toBe(1);
      runs++;
      await new Promise((done) => setTimeout(done, 5));
      active--;
      if (runs === 1) throw new Error("first run fails");
    });
    const results = await Promise.allSettled([run(), run(), run(), run()]);
    expect(runs).toBe(2);
    expect(results.map((result) => result.status)).toEqual(["rejected", "fulfilled", "fulfilled", "fulfilled"]);
  });
});

describe("the last-minute warning", () => {
  const before = (left: number, host = "a.com") => ({ sites: [], since: 0, front: { host, closesAt: left * 1000 } });
  const ending = (left: number) => ({ at: 10_000 + left * 1000, kind: "limit" as const });
  it("comes once, when the last minute begins", () => {
    expect(warningDue(before(75), "a.com", ending(60), 10_000)).toBe(true);
    expect(warningDue(before(50), "a.com", ending(40), 10_000)).toBe(false);
    expect(warningDue(before(300), "a.com", ending(290), 10_000)).toBe(false);
  });
  it("doesn't come for a site that was just opened", () => {
    expect(warningDue(before(75, "b.com"), "a.com", ending(40), 10_000)).toBe(false);
    expect(warningDue(null, "a.com", ending(40), 10_000)).toBe(false);
  });
});

describe("rules for Chrome", () => {
  it("asks for nothing when nothing is blocked", () => expect(netRules(facts("2027-01-03 12:00", [rule({ limit: { minutes: 5, shared: true } })]))).toEqual([]));
  it("sends blocked sites to the block page", () => {
    const [first] = netRules(facts("2027-01-03 12:00", [rule({ limit: { minutes: 0, shared: true } })]));
    expect(first).toMatchObject({ condition: { requestDomains: ["example.com"], resourceTypes: ["main_frame"] }, action: { redirect: { regexSubstitution: "chrome-extension://me/blocked.html#\\0" } } });
  });
  it("matches a section and not its neighbours", () => {
    const reels = new RegExp(sectionPattern(SECTIONS[0]!));
    for (const path of ["reels", "reels/", "reels/abc/?x=1", "reels?x", "reels#x", "/reels/abc"]) expect(`https://www.instagram.com/${path}`).toMatch(reels);
    for (const path of ["", "reel/abc", "reelsy", "p/reels", "?next=/reels"]) expect(`https://www.instagram.com/${path}`).not.toMatch(reels);
  });
});

describe("access", () => {
  it("asks for one site and its subdomains", () => {
    expect(patternFor("instagram.com")).toBe("*://*.instagram.com/*");
    expect(patternFor("192.168.1.20")).toBe("*://192.168.1.20/*");
    expect(serverPattern("https://my.example:8443")).toBe("https://my.example/*");
  });
  it.each<[string, string, boolean]>([
    ["<all_urls>", "*://*.a.com/*", true],
    ["*://*/*", "https://me.example/*", true],
    ["*://*.a.com/*", "*://*.b.a.com/*", true],
    ["*://*.a.com/*", "*://*.nota.com/*", false],
    ["*://*.b.a.com/*", "*://*.a.com/*", false],
    ["https://*/*", "*://*.a.com/*", false],
  ])("knows whether %s includes %s", (wide, narrow, answer) => expect(covers(wide, narrow)).toBe(answer));
  it("lists the sites of rules and sections once", () => {
    expect(sitesOf({ rules: [rule({ sites: ["instagram.com"] })], sections: ["INSTAGRAM_REELS", "YOUTUBE_SHORTS"] }, null)).toEqual(["instagram.com", "youtube.com"]);
  });
});

describe("the server", () => {
  afterEach(() => vi.unstubAllGlobals());
  it.each([
    ["https://me.example.workers.dev/", "https://me.example.workers.dev"],
    [" https://a.example/path?x=1 ", "https://a.example"],
    ["http://localhost:8787", "http://localhost:8787"],
  ])("accepts %s", (input, address) => expect(parseServerAddress(input)).toBe(address));
  it.each(["http://a.example", "a.example", "", "ftp://a.example", "https://user:pw@a.example", "javascript:1"])("refuses %s", (input) => expect(parseServerAddress(input)).toBeNull());

  const answer = (response: () => unknown) => {
    const fetch = vi.fn(async (..._: unknown[]) => response());
    vi.stubGlobal("fetch", fetch);
    return fetch;
  };
  it("sends the key and nothing else, and never follows a redirect", async () => {
    const fetch = answer(() => new Response(JSON.stringify({ version: 1, dayStartMinute: 0, rules: [] })));
    expect(await fetchRules("https://a.example", "secret")).toHaveProperty("ruleSet");
    const [url, options] = fetch.mock.calls[0] as [URL, RequestInit];
    expect(url.href).toBe("https://a.example/v1/rules");
    expect(options).toMatchObject({ headers: { Authorization: "Bearer secret" }, redirect: "error", credentials: "omit" });
    expect(options.body).toBeUndefined();
  });
  it("stops reading an answer that doesn't end", async () => {
    let sent = 0;
    const endless = new ReadableStream({ pull: (stream) => { sent += 100_000; stream.enqueue(new Uint8Array(100_000)); } });
    answer(() => new Response(endless));
    expect(await fetchRules("https://a.example", "k")).toEqual({ problem: "badAnswer" });
    expect(sent).toBeLessThan(1_500_000);
  });
  it.each<[string, () => unknown, string]>([
    ["a wrong key", () => new Response("", { status: 401 }), "wrongKey"],
    ["a broken server", () => new Response("", { status: 500 }), "unreachable"],
    ["no network", () => { throw new TypeError("offline"); }, "unreachable"],
    ["a page instead of rules", () => new Response("<html>"), "badAnswer"],
    ["a newer format", () => new Response('{"version":2}'), "newerVersion"],
    ["an answer that says it is huge", () => new Response("{}", { headers: { "content-length": "9000000" } }), "badAnswer"],
    ["a huge answer", () => new Response("1".repeat(1_000_001)), "badAnswer"],
  ])("names the problem: %s", async (_, response, problem) => {
    answer(response);
    expect(await fetchRules("https://a.example", "k")).toEqual({ problem });
  });
});
