import { readFileSync } from "node:fs";
import { FakeEvent } from "./events";
import { FakeStorage } from "./fake-storage";

const MANIFEST = JSON.parse(readFileSync("public/manifest.json", "utf8"));
const SELF = "chrome-extension://me/";
/** chrome.idle says "idle" after this many quiet seconds here. */
const IDLE_AFTER_S = 120;
type Tab = { id: number; windowId: number; active: boolean; audible: boolean; discarded: boolean; incognito: boolean; url: string; pendingUrl?: string };
type NetRule = chrome.declarativeNetRequest.Rule;

const siteIn = (pattern: string) => pattern.replace(/^[a-z*]+:\/\//, "").replace(/\/\*$/, "");

/** As in Chrome: one single pattern of the manifest has to cover every scheme that is asked for. */
function mayAskFor(origin: string): boolean {
  const [scheme] = origin.split("://");
  return MANIFEST.optional_host_permissions.some((pattern: string) => pattern === "*://*/*" || pattern === `${scheme}://*/*`);
}

/**
 * A small stand-in for Chrome that follows its documentation: addresses are hidden without access,
 * rules redirect only where there is access, and events fire as Chrome fires them.
 * It proves our own logic. It can't prove that Chrome behaves as documented; the browser tests do.
 */
export class FakeChrome {
  tabs: Tab[] = [];
  access = new Set<string>();
  netRules: NetRule[] = [];
  focused = true;
  idleState = "active";
  private idleSince = 0;
  /** Tabs that show a playing video. */
  playing = new Set<number>();
  badge = { text: "", byTab: new Map<number, string>(), icon: "" };
  pills: { tabId: number; text: string }[] = [];
  loaded: string[] = [];
  asked: string[][] = [];
  answer = true;
  /** Tabs whose page holds on with "Leave site?" when it is sent away. */
  holding = new Set<number>();
  inject: () => Promise<void> = async () => undefined;
  private alarms = new Map<string, { timer: NodeJS.Timeout; period?: number }>();

  private events = {
    changed: new FakeEvent(), updated: new FakeEvent(), activated: new FakeEvent(), removed: new FakeEvent(), replaced: new FakeEvent(),
    focus: new FakeEvent(), idle: new FakeEvent(), added: new FakeEvent(), revoked: new FakeEvent(), alarm: new FakeEvent(),
    message: new FakeEvent(), startup: new FakeEvent(), installed: new FakeEvent(),
  };
  local = new FakeStorage("local", this.events.changed);
  session = new FakeStorage("session", this.events.changed);

  /** Opens an address the way a person does: Chrome's rules come first, then the page loads. */
  open(url: string, options: Partial<Tab> = {}): Tab {
    const tab: Tab = { id: this.tabs.length + 1, windowId: 1, active: true, audible: false, discarded: false, incognito: false, url: "", ...options };
    if (tab.active) for (const other of this.tabs) if (other.windowId === tab.windowId) other.active = false;
    this.tabs.push(tab);
    this.go(tab, url);
    return tab;
  }

  go(tab: Tab, url: string): void {
    const target = this.redirect(url);
    if (target === url && url.startsWith("http")) this.loaded.push(url);
    this.show(tab, target);
  }

  /** A change of address inside a page, or a page brought back by Back: no request is made. */
  show(tab: Tab, url: string): void {
    tab.url = url;
    this.badge.byTab.delete(tab.id);
    this.events.updated.emit(tab.id, { status: "loading", ...(this.sees(url) && { url }) }, tab);
  }

  activate(tab: Tab): void {
    for (const other of this.tabs) if (other.windowId === tab.windowId) other.active = other === tab;
    this.events.activated.emit({ tabId: tab.id });
  }
  setIdle(state: string): void { this.idleState = state; this.idleSince = Date.now() - IDLE_AFTER_S * 1000; this.events.idle.emit(state); }
  setFocus(focused: boolean): void { this.focused = focused; this.events.focus.emit(focused ? 1 : -1); }
  setAudible(tab: Tab, audible: boolean): void { tab.audible = audible; this.events.updated.emit(tab.id, { audible }, tab); }
  install(): void { this.events.installed.emit({ reason: "install" }); }
  startup(): void { this.events.startup.emit(); }

  /** The worker is stopped: its listeners and variables are gone; storage, alarms and rules stay. */
  stopWorker(): void { for (const event of Object.values(this.events)) event.clear(); }
  /** Chrome is closed: tabs and session values are gone as well. */
  close(): void { this.stopWorker(); this.tabs = []; this.session.data = {}; }

  private sees(url: string): boolean {
    if (url.startsWith(SELF)) return true;
    // A blob: address belongs to the site that made it.
    const inner = url.replace(/^blob:/, "");
    return this.allows(URL.canParse(inner) ? new URL(inner).hostname.replace(/\.$/, "") : "");
  }

  private allows(host: string): boolean {
    return [...this.access].some((pattern) => {
      const site = siteIn(pattern);
      return site === "*" || host === site || (site.startsWith("*.") && (host === site.slice(2) || host.endsWith(site.slice(1))));
    });
  }

  private redirect(url: string): string {
    if (!this.sees(url)) return url;
    const host = new URL(url).hostname;
    const rule = this.netRules.find(({ condition }) =>
      condition.requestDomains!.some((domain) => host === domain || host.endsWith(`.${domain}`)) && new RegExp(condition.regexFilter!, "i").test(url),
    );
    return rule ? url.replace(new RegExp(rule.condition.regexFilter!, "i"), rule.action.redirect!.regexSubstitution!.replace("\\0", () => "$&")) : url;
  }

  private byId(id: number): Tab {
    const tab = this.tabs.find((one) => one.id === id);
    if (!tab) throw new Error(`No tab with id: ${id}.`);
    return tab;
  }

  api = {
    runtime: {
      id: "me",
      getURL: (path: string) => SELF + path,
      openOptionsPage: async () => void this.open(`${SELF}options.html`),
      onStartup: this.events.startup, onInstalled: this.events.installed, onMessage: this.events.message,
      sendMessage: (message: unknown) => new Promise((done) => void this.events.message.emit(message, { id: "me" }, done)),
    },
    storage: { local: this.local, session: this.session, onChanged: this.events.changed },
    tabs: {
      onUpdated: this.events.updated, onActivated: this.events.activated, onRemoved: this.events.removed, onReplaced: this.events.replaced,
      query: async () => this.tabs.filter((tab) => !tab.discarded).map((tab) => ({ ...tab, url: this.sees(tab.url) ? tab.url : undefined })),
      create: async ({ url }: { url: string }) => this.open(url),
      update: async (first: number | { url: string }, second?: { url: string }) => {
        const tab = typeof first === "number" ? this.byId(first) : this.tabs.find((one) => one.active)!;
        const { url } = typeof first === "number" ? second! : first;
        if (tab.incognito && url.startsWith(SELF)) throw new Error("not in a private window");
        if (this.holding.has(tab.id)) tab.pendingUrl = url;
        else this.go(tab, url);
      },
    },
    windows: { onFocusChanged: this.events.focus, getLastFocused: async () => ({ id: 1, focused: this.focused }) },
    idle: { onStateChanged: this.events.idle, setDetectionInterval: () => undefined, queryState: async (seconds: number) =>
      this.idleState === "idle" && Date.now() - this.idleSince < seconds * 1000 ? "active" : this.idleState },
    alarms: {
      onAlarm: this.events.alarm,
      get: async (name: string) => (this.alarms.has(name) ? { name } : undefined),
      clear: async (name: string) => { clearTimeout(this.alarms.get(name)?.timer); return this.alarms.delete(name); },
      create: async (name: string, { when, periodInMinutes, delayInMinutes }: { when?: number; periodInMinutes?: number; delayInMinutes?: number }) => {
        clearTimeout(this.alarms.get(name)?.timer);
        const wait = when !== undefined ? Math.max(0, when - Date.now()) : (delayInMinutes ?? periodInMinutes!) * 60_000;
        const ring = () => {
          if (periodInMinutes) this.alarms.set(name, { timer: setTimeout(ring, periodInMinutes * 60_000) });
          else this.alarms.delete(name);
          this.events.alarm.emit({ name });
        };
        this.alarms.set(name, { timer: setTimeout(ring, wait) });
      },
    },
    permissions: {
      onAdded: this.events.added, onRemoved: this.events.revoked,
      contains: async ({ origins }: { origins: string[] }) => origins.every((origin) => this.allows(siteIn(origin).replace(/^\*\./, ""))),
      getAll: async () => ({ origins: [...this.access] }),
      request: async ({ origins }: { origins: string[] }) => {
        if (!origins.every(mayAskFor)) throw new Error("Only permissions specified in the manifest may be requested.");
        const missing = origins.filter((origin) => !this.access.has(origin));
        if (missing.length === 0) return true;
        this.asked.push(missing);
        if (!this.answer) return false;
        for (const origin of missing) this.access.add(origin);
        this.events.added.emit({ origins: missing });
        return true;
      },
      remove: async ({ origins }: { origins: string[] }) => {
        for (const origin of origins) this.access.delete(origin);
        this.events.revoked.emit({ origins });
        return true;
      },
    },
    declarativeNetRequest: {
      getDynamicRules: async () => structuredClone(this.netRules),
      updateDynamicRules: async ({ removeRuleIds = [], addRules = [] }: { removeRuleIds?: number[]; addRules?: NetRule[] }) => {
        this.netRules = [...this.netRules.filter((rule) => !removeRuleIds.includes(rule.id)), ...structuredClone(addRules)];
        if (new Set(this.netRules.map((rule) => rule.id)).size !== this.netRules.length) throw new Error("duplicate rule id");
      },
    },
    action: {
      setIcon: async ({ path }: { path: Record<string, string> }) => void (this.badge.icon = path[16]!),
      setTitle: async () => undefined, setBadgeTextColor: async () => undefined, setBadgeBackgroundColor: async () => undefined,
      setBadgeText: async ({ text, tabId }: { text: string; tabId?: number }) => {
        if (tabId === undefined) this.badge.text = text;
        else this.badge.byTab.set(this.byId(tabId).id, text);
      },
    },
    scripting: { executeScript: async ({ target, args }: any) => {
      // Only the note has a text. Without one, the page is asked whether a video plays.
      if (args) this.pills.push({ tabId: target.tabId, text: args[0] });
      await this.inject();
      return [{ result: args ? undefined : this.playing.has(target.tabId) }];
    } },
    extension: { isAllowedIncognitoAccess: async () => false },
  };
}
