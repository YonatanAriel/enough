import type { Ending } from "../core/ahead";
import { MINUTE } from "../core/time";
import { messagesFor } from "../i18n";
import type { Counting, Language } from "../storage/keys";
import { showPill } from "./pill";

/** Due once, when the last minute begins. Not when the site was opened with less than a minute left. */
export function warningDue(before: Counting | null, host: string, ending: Ending, now: number): boolean {
  if (!before?.front?.closesAt || before.front.host !== host) return false;
  const leftBefore = before.front.closesAt - before.since;
  const leftNow = ending.at - now;
  return leftNow > 0 && leftNow <= MINUTE && leftBefore > MINUTE;
}

/** Not waited for: a page that never finishes loading would otherwise hold up all the blocking. */
export function warn(tabId: number, site: string, ending: Ending, language: Language): void {
  const messages = messagesFor(language);
  const text = messages.warning[ending.kind](site);
  // The page may refuse or may be gone; then there is no warning.
  chrome.scripting
    .executeScript({ target: { tabId }, injectImmediately: true, func: showPill, args: [text, messages.direction] })
    .catch(() => undefined);
}
