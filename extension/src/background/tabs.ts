import { blockOf, type Facts } from "../core/decide";
import { ownAddress, parsePage } from "../core/sites";
import type { Page } from "../core/types";
import { watchesVideo } from "./watching";

/** Seconds without mouse or keyboard after which the owner counts as away. */
export const AWAY_AFTER_S = 120;

export interface OpenTab {
  id: number;
  address: string;
  page: Page;
  tab: chrome.tabs.Tab;
}

/** Open tabs of the owner's chosen sites. Chrome leaves out the address of every other tab. */
export async function openTabs(): Promise<OpenTab[]> {
  const tabs = await chrome.tabs.query({ discarded: false });
  return tabs.flatMap((tab) => {
    // The page that is on the screen, or the coming one in a tab that shows nothing yet.
    const address = ownAddress(tab.url || tab.pendingUrl);
    const page = parsePage(address);
    return page && address && tab.id !== undefined ? [{ id: tab.id, address, page, tab }] : [];
  });
}

/** Replaces blocked tabs with the block page. Returns the tabs that stay open. */
export async function closeBlocked(tabs: OpenTab[], facts: Facts): Promise<OpenTab[]> {
  const blocked = tabs.filter(({ page }) => blockOf(page, facts) !== null);
  await Promise.all(blocked.map(showBlockPage));
  return tabs.filter((tab) => !blocked.includes(tab));
}

/** The tabs in use: the one in front while someone is there, and any that plays sound (a floating video is use too). */
export async function tabsInUse(tabs: OpenTab[]): Promise<{ front: OpenTab | null; inUse: OpenTab[] }> {
  const state = await chrome.idle.queryState(AWAY_AFTER_S);
  if (state === "locked") return { front: null, inUse: [] };

  const window = await chrome.windows.getLastFocused().catch(() => null);
  const inFront = tabs.find(({ tab }) => tab.active && window?.focused && tab.windowId === window.id) ?? null;
  const someoneThere = state === "active" || inFront?.tab.audible || (inFront && (await watchesVideo(inFront.id)));
  const front = someoneThere ? inFront : null;
  return { front, inUse: tabs.filter((tab) => tab === front || tab.tab.audible) };
}

async function showBlockPage({ id, address, tab }: OpenTab): Promise<void> {
  // Chrome may still be asking "Leave site?". Sending the tab away again would ask twice.
  if (tab.pendingUrl?.startsWith(chrome.runtime.getURL("blocked.html"))) return;
  // Chrome never shows an extension's page in a private window, so those get a clean tab.
  const url = tab.incognito ? "chrome://newtab/" : `${chrome.runtime.getURL("blocked.html")}#${address}`;
  // The tab may have been closed a moment ago; then there is nothing left to do.
  await chrome.tabs.update(id, { url }).catch(() => undefined);
}
