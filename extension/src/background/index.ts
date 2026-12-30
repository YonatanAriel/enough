import { onAsk } from "../messages";
import { returnUnused, sitesOf } from "../storage/access";
import { onSaved, read } from "../storage/store";
import { ALARMS, setSyncAlarm } from "./alarms";
import { guard } from "./guard";
import { syncPhone } from "../phone/sync";
import { AWAY_AFTER_S } from "./tabs";

// Listeners must be set here, at the top level: Chrome wakes the worker for an event only if
// the listener is already there when this file has run.

const look = () => void guard().catch(console.error);

chrome.tabs.onUpdated.addListener((_id, change) => {
  if (change.url !== undefined || change.status !== undefined || change.audible !== undefined) look();
});
chrome.tabs.onActivated.addListener(look);
chrome.tabs.onRemoved.addListener(look);
chrome.tabs.onReplaced.addListener(look);
chrome.windows.onFocusChanged.addListener(look);
chrome.idle.onStateChanged.addListener(look);
chrome.permissions.onAdded.addListener(look);
chrome.permissions.onRemoved.addListener(look);

chrome.alarms.onAlarm.addListener((alarm) => {
  if (alarm.name === ALARMS.sync) void syncPhone();
  else look();
});

/** What the guard itself writes must not wake it again. */
const OWN_WRITES = new Set(["usage"]);
onSaved((keys) => {
  if (keys.some((key) => !OWN_WRITES.has(key))) look();
  if (keys.includes("phoneKey")) void prepareSync();
});

onAsk(async (request) => {
  if (request === "look") await guard();
  if (request === "sync") await syncPhone();
  if (request === "returnUnusedAccess") await returnUnusedAccess();
});

chrome.runtime.onStartup.addListener(() => void start());
chrome.runtime.onInstalled.addListener(({ reason }) => {
  void start();
  if (reason === "install") void chrome.runtime.openOptionsPage();
});

async function start(): Promise<void> {
  chrome.idle.setDetectionInterval(AWAY_AFTER_S);
  await guard();
  await prepareSync();
  await syncPhone();
  await returnUnusedAccess();
}

async function prepareSync(): Promise<void> {
  const { phoneKey } = await read("phoneKey");
  await setSyncAlarm(phoneKey !== null);
}

async function returnUnusedAccess(): Promise<void> {
  const { laptopRules, phone } = await read("laptopRules", "phone");
  await returnUnused(sitesOf(laptopRules, phone?.rules), phone?.address ?? null);
}
