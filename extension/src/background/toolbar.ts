import { messagesFor } from "../i18n";
import type { Language } from "../storage/keys";

const COLOURS = { left: "#EDA420", quiet: "#5B7478", text: "#10262A" };
const LONGEST_SHOWN_MIN = 99;

export type ToolbarState =
  | { state: "off" }
  | { state: "needsAccess" }
  | { state: "failed" }
  | { state: "on"; tabId: number | null; msLeft: number | null };

/** The icon in Chrome's toolbar: grey when off, minutes left when the site in front has an end coming. */
export async function showInToolbar(toolbar: ToolbarState, language: Language): Promise<void> {
  const messages = messagesFor(language);
  const off = toolbar.state === "off";
  const general = off ? messages.toolbar.offBadge : toolbar.state === "on" ? "" : "!";
  await Promise.all([
    chrome.action.setIcon({ path: iconPaths(off ? "off" : "on") }),
    chrome.action.setTitle({ title: messages.toolbar[toolbar.state] }),
    chrome.action.setBadgeTextColor({ color: off ? "#FFFFFF" : COLOURS.text }),
    chrome.action.setBadgeBackgroundColor({ color: off ? COLOURS.quiet : COLOURS.left }),
    chrome.action.setBadgeText({ text: general }),
  ]);
  if (toolbar.state !== "on" || toolbar.tabId === null) return;
  const minutes = toolbar.msLeft === null ? Infinity : Math.ceil(toolbar.msLeft / 60_000);
  const text = minutes <= LONGEST_SHOWN_MIN ? String(minutes) : "";
  await chrome.action.setBadgeText({ tabId: toolbar.tabId, text }).catch(() => undefined);
}

const iconPaths = (name: "on" | "off") => ({ 16: `icons/${name}-16.png`, 32: `icons/${name}-32.png` });
