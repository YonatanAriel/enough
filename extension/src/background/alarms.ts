import { HEARTBEAT_MS } from "./counter";

export const ALARMS = { change: "change", heartbeat: "heartbeat", sync: "sync", access: "access" } as const;

let shortTimer: ReturnType<typeof setTimeout> | undefined;

/** Wakes the extension at the next moment something changes. Nothing runs in between. */
export async function wakeAt(moment: number | null, wake: () => void): Promise<void> {
  clearTimeout(shortTimer);
  if (moment === null) {
    await chrome.alarms.clear(ALARMS.change);
    return;
  }
  // Chrome may round an alarm up to 30 seconds, so a plain timer covers a moment that is closer.
  const wait = Math.max(0, moment - Date.now());
  if (wait <= HEARTBEAT_MS) shortTimer = setTimeout(wake, wait);
  await chrome.alarms.create(ALARMS.change, { when: moment });
}

export async function setHeartbeat(on: boolean): Promise<void> {
  await setRepeating(ALARMS.heartbeat, on ? HEARTBEAT_MS / 60_000 : null);
}

export async function setSyncAlarm(on: boolean): Promise<void> {
  await setRepeating(ALARMS.sync, on ? 5 : null);
}

/** Leaves time to undo a deleted rule. An alarm, because the page that asked may be closed by then. */
export async function returnAccessSoon(): Promise<void> {
  await chrome.alarms.create(ALARMS.access, { delayInMinutes: 1 });
}

async function setRepeating(name: string, minutes: number | null): Promise<void> {
  const existing = await chrome.alarms.get(name);
  if (minutes === null) await chrome.alarms.clear(name);
  else if (!existing) await chrome.alarms.create(name, { periodInMinutes: minutes });
}
