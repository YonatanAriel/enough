// @vitest-environment happy-dom
import { render, type ComponentChild } from "preact";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { emptyRuleSet, type Rule } from "../../src/core/types";
import { BlockedPage } from "../../src/ui/blocked/BlockedPage";
import { readTarget } from "../../src/ui/blocked/target";
import { Options } from "../../src/ui/options/Options";
import { Popup } from "../../src/ui/popup/Popup";
import { at, EVERY_DAY } from "../unit/helpers";
import { FakeChrome } from "./fake-chrome";

let fake: FakeChrome;
const SITE = "https://www.instagram.com/";
const zero: Rule = { id: "l", name: "Evening", enabled: true, sites: ["instagram.com"], limit: { minutes: 0, shared: true } };
const night: Rule = { id: "h", name: "", enabled: true, sites: ["instagram.com"], blockedHours: [{ days: EVERY_DAY, startMinute: 22 * 60, endMinute: 7 * 60 }] };
const withRules = (...rules: Rule[]) => ({ ...emptyRuleSet(), rules });

/** The stand-in page announces a new "#…" address by the real clock, everything else runs on the pretend one. */
const realTimeout = setTimeout;
const soon = async () => {
  await new Promise((done) => realTimeout(done, 25));
  await vi.advanceTimersByTimeAsync(120);
};
const show = async (screen: ComponentChild) => {
  render(screen, document.body);
  await soon();
};
const text = () => document.body.textContent;
const find = (selector: string, words = "") =>
  [...document.querySelectorAll<HTMLElement>(selector)].find((one) => `${one.textContent} ${one.getAttribute("aria-label") ?? ""}`.includes(words))!;
const click = async (selector: string, words = "") => {
  find(selector, words).click();
  await soon();
};
const type = async (label: string, value: string) => {
  const input = find("label", label).querySelector("input") ?? document.querySelector<HTMLInputElement>("#site")!;
  input.focus();
  input.value = value;
  input.dispatchEvent(new Event("input", { bubbles: true }));
  await soon();
  input.blur();
  await soon();
};
const submit = async () => {
  document.querySelector("form")!.dispatchEvent(new Event("submit", { bubbles: true, cancelable: true }));
  await soon();
};
const saved = () => fake.local.data as any;

beforeEach(async () => {
  vi.useFakeTimers({ now: at("2027-01-03 23:00") });
  fake = new FakeChrome();
  vi.stubGlobal("chrome", fake.api);
  vi.stubGlobal("scrollTo", () => undefined);
  location.hash = "";
  fake.local.data = { language: "en" };
  vi.resetModules();
  await import("../../src/background/index");
});
afterEach(async () => {
  render(null, document.body);
  fake.close();
  await soon();
  vi.useRealTimers();
  vi.unstubAllGlobals();
});

describe("the popup", () => {
  it("invites to add a site when there are no rules", async () => {
    await show(<Popup />);
    expect(text()).toContain("No rules yet");
    await click("button", "Add a site");
    expect(fake.tabs.at(-1)!.url).toBe("chrome-extension://me/options.html#new");
  });

  it("turns blocking off and on with one click each", async () => {
    fake.access.add("*://*.instagram.com/*");
    await fake.local.set({ laptopRules: withRules(zero) });
    await show(<Popup />);
    expect(fake.netRules).toHaveLength(1);
    await click("[role=switch]");
    expect(text()).toContain("Blocking is off");
    expect(fake.netRules).toEqual([]);
    await click("[role=switch]");
    expect(text()).toContain("Always blocked");
    expect(fake.netRules).toHaveLength(1);
  });

  it("says when a site still needs approval", async () => {
    await fake.local.set({ laptopRules: withRules(zero) });
    await show(<Popup />);
    expect(text()).toContain("1 site isn't blocked yet");
  });

  it("is in Hebrew, right to left, unless English was chosen", async () => {
    fake.local.data = {};
    await show(<Popup />);
    expect(document.documentElement.dir).toBe("rtl");
    expect(text()).toContain("החסימה פועלת");
    await click("button", "English");
    expect(document.documentElement.dir).toBe("ltr");
    expect(text()).toContain("Blocking is on");
  });
});

describe("the settings page", () => {
  it("makes a rule and asks Chrome only for its sites", async () => {
    await show(<Options />);
    await click("button", "Add a rule");
    await submit();
    expect(find("[role=alert]").textContent).toBe("Add at least one site.");
    await type("Sites", "https://www.Instagram.com/x facebook.com");
    await click("[role=switch]", "Daily limit");
    await type("minutes a day", "45");
    await submit();
    expect(saved().laptopRules.rules).toMatchObject([{ sites: ["instagram.com", "facebook.com"], limit: { minutes: 45, shared: true } }]);
    expect(fake.asked).toEqual([["*://*.instagram.com/*", "*://*.facebook.com/*"]]);
    expect(find(".rule-status").textContent).toBe("45 min left today");
  });

  it("keeps the rule and says what is missing when Chrome's question is refused", async () => {
    fake.answer = false;
    await fake.local.set({ laptopRules: withRules(zero) });
    await show(<Options />);
    await click("button", "Approve");
    expect(find(".rule-status").textContent).toContain("Chrome needs your approval");
    fake.answer = true;
    await click("button", "Approve");
    expect(find(".rule-status").textContent).toBe("Always blocked");
  });

  it("deletes a rule, brings it back, and gives access back only when it is really gone", async () => {
    fake.access.add("*://*.instagram.com/*");
    await fake.local.set({ laptopRules: withRules(zero) });
    await show(<Options />);
    const remove = async () => {
      await click("button", "Edit: Evening");
      await click("button", "Delete rule");
    };
    await remove();
    expect(saved().laptopRules.rules).toEqual([]);
    await click("button", "Undo");
    expect(saved().laptopRules.rules).toHaveLength(1);
    await vi.advanceTimersByTimeAsync(61_000);
    expect(fake.access.size).toBe(1);
    await remove();
    await vi.advanceTimersByTimeAsync(61_000);
    expect(fake.access.size).toBe(0);
  });

  it("leaves without saving on Cancel", async () => {
    await fake.local.set({ laptopRules: withRules(zero) });
    await show(<Options />);
    await click("button", "Edit: Evening");
    await type("minutes a day", "99");
    await click("button", "Cancel");
    expect(saved().laptopRules.rules).toEqual([zero]);
  });

  it("switches a rule and a section off and on", async () => {
    await fake.local.set({ laptopRules: withRules(zero) });
    await show(<Options />);
    await click("[role=switch]", "Rule “Evening”");
    expect(saved().laptopRules.rules[0].enabled).toBe(false);
    await click("[role=switch]", "Instagram Reels");
    expect(saved().laptopRules.sections).toEqual(["INSTAGRAM_REELS"]);
    await click("[role=switch]", "Instagram Reels");
    expect(saved().laptopRules.sections).toEqual([]);
  });

  it("sets the day start in quarter hours and refuses nonsense", async () => {
    await show(<Options />);
    await type("A new day starts at", "3:07");
    expect(saved().laptopRules.dayStartMinute).toBe(180);
    await type("A new day starts at", "99");
    expect(saved().laptopRules.dayStartMinute).toBe(180);
  });

  it("connects to the server only with a key that works, and forgets everything on disconnect", async () => {
    let status = 401;
    vi.stubGlobal("fetch", async () => (status === 200 ? Response.json(withRules(zero)) : new Response("", { status })));
    await show(<Options />);
    await type("Server address", "http://server.example");
    await type("Key for this computer", "k");
    await submit();
    expect(find("[role=alert]").textContent).toContain("https://");
    expect(fake.asked).toEqual([]);
    await type("Server address", "https://server.example");
    await submit();
    expect(find("[role=alert]").textContent).toContain("refused the key");
    expect(saved().phoneKey ?? null).toBeNull();
    status = 200;
    await submit();
    expect(text()).toContain("Connected to server.example");
    expect(text()).toContain("From your phone");
    expect(find("button", "Edit")).toBeUndefined();
    await click("button", "Disconnect");
    expect(saved()).toMatchObject({ phone: null, phoneKey: null });
    expect(fake.access.size).toBe(0);
  });
});

describe("the block page", () => {
  const open = (address: string) => show(<BlockedPage target={readTarget(`#${address}`)} />);
  beforeEach(() => void fake.access.add("*://*.instagram.com/*"));

  it("says what is blocked, by which rule, and until when", async () => {
    await fake.local.set({ laptopRules: withRules(night) });
    await open(SITE);
    expect(find("h1").textContent).toBe("instagram.com is blocked now");
    expect(find(".big-time").textContent).toBe("07:00");
    expect(text()).toContain("Your rule: instagram.com");
    await click("button", "Change the rule");
    expect(fake.tabs.at(-1)!.url).toBe("chrome-extension://me/options.html#rule/h");
  });

  it("says that a time limit is over, and never says an hour that isn't coming", async () => {
    await fake.local.set({ laptopRules: withRules(zero) });
    await open(SITE);
    expect(find("h1").textContent).toBe("Today's time for instagram.com is up");
    expect(text()).toContain("Blocked at all times");
  });

  it("shows the owner's own name for the site, not words from a visited address", async () => {
    await fake.local.set({ laptopRules: withRules(night) });
    await open("https://call-0800-123.instagram.com/");
    expect(find("h1").textContent).toBe("instagram.com is blocked now");
  });

  it("offers the way back for a section", async () => {
    await fake.local.set({ laptopRules: { ...emptyRuleSet(), sections: ["INSTAGRAM_REELS"] } });
    await open(`${SITE}reels/x`);
    expect(find("a").getAttribute("href")).toBe(SITE);
  });

  it("changes quietly when the block ends", async () => {
    await fake.local.set({ laptopRules: withRules(night) });
    await open(SITE);
    await vi.advanceTimersByTimeAsync(8 * 3_600_000 + 6_000);
    expect(find("h1").textContent).toBe("instagram.com isn't blocked now");
    expect(find("a").getAttribute("href")).toBe(SITE);
  });

  it.each(["https://evil.example/", "javascript:alert(1)", "", "https://instagram.com@evil.example/"])("offers nothing for %j", async (address) => {
    await fake.local.set({ laptopRules: withRules(zero) });
    await open(address);
    expect(find("h1").textContent).toBe("Nothing is blocked here");
    expect(find("a")).toBeUndefined();
  });
});
