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

export async function warn(tabId: number, site: string, ending: Ending, language: Language): Promise<void> {
  const messages = messagesFor(language);
  const text = messages.warning[ending.kind](site);
  // The page may refuse or may be gone. A missed warning must never stop the blocking.
  await chrome.scripting
    .executeScript({ target: { tabId }, func: showPill, args: [text, messages.direction] })
    .catch(() => undefined);
}
