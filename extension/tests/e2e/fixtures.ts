import { mkdtempSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";
import { chromium, expect, test as base, type BrowserContext, type Page, type Worker } from "@playwright/test";
import type { Saved } from "../../src/storage/keys";
import { startWeb, type Web } from "./web";

export interface Browser {
  context: BrowserContext;
  id: string;
  worker: () => Promise<Worker>;
  save: (values: Partial<Saved>) => Promise<void>;
  /** Waits until the worker has acted on a click. A page shows the change a moment before Chrome has the new rules. */
  settled: () => Promise<void>;
  read: <K extends keyof Saved>(key: K) => Promise<Saved[K]>;
  open: (screen: string) => Promise<Page>;
  visit: (address: string) => Promise<Page>;
  restart: () => Promise<Browser>;
}

export const test = base.extend<{ build: string; window_: boolean; web: Web; browser_: Browser }>({
  build: [".test/allowed", { option: true }],
  window_: [false, { option: true }],
  web: async ({}, use) => {
    const web = await startWeb();
    await use(web);
    web.close();
  },
  browser_: async ({ web, build, window_ }, use) => {
    const profile = mkdtempSync(join(tmpdir(), "enough-"));
    const started: Browser[] = [];
    const start = async (): Promise<Browser> => {
      const browser = await launch(profile, resolve(build), web, !window_, async () => {
        await started.at(-1)!.context.close();
        return start();
      });
      started.push(browser);
      return browser;
    };
    await use(await installed(await start()));
    await started.at(-1)!.context.close();
  },
});

/** A new extension opens its settings by itself. Wait for that, or the page would jump in front of a test that has begun. */
async function installed(browser: Browser): Promise<Browser> {
  const welcome = () => browser.context.pages().find((page) => page.url().endsWith("/options.html"));
  await expect.poll(() => welcome() !== undefined).toBe(true);
  // Not closed: it can be the only tab, and Chrome leaves with its last tab.
  await welcome()!.goto("about:blank");
  return browser;
}

async function launch(profile: string, extension: string, web: Web, headless: boolean, restart: Browser["restart"]): Promise<Browser> {
  const context = await chromium.launchPersistentContext(profile, {
    channel: "chromium",
    headless,
    ignoreHTTPSErrors: true,
    viewport: { width: 1280, height: 800 },
    args: [
      `--disable-extensions-except=${extension}`,
      `--load-extension=${extension}`,
      `--host-resolver-rules=MAP * 127.0.0.1:${web.port}`,
      "--ignore-certificate-errors",
    ],
  });
  const worker = async () => context.serviceWorkers().find((one) => one.url().startsWith("chrome-extension:")) ?? context.waitForEvent("serviceworker");
  const id = new URL((await worker()).url()).host;

  const page = async (address: string) => {
    const tab = await context.newPage();
    // A redirect to the block page looks like an aborted visit to the test tool.
    await tab.goto(address).catch(() => undefined);
    return tab;
  };
  // Values are written from a page of the extension, because its worker may be asleep.
  const inside = async <T, A>(run: (argument: A) => Promise<T>, argument: A): Promise<T> => {
    const tab = await context.newPage();
    await tab.goto(`chrome-extension://${id}/options.html`);
    const result = await tab.evaluate(run as never, argument as never);
    await tab.close();
    return result as T;
  };
  const settled = () => inside(async () => void (await chrome.runtime.sendMessage("look")), null);
  return {
    context,
    id,
    worker,
    restart,
    save: async (values) => {
      await inside(async (saved) => void (await chrome.storage.local.set(saved)), values as Record<string, unknown>);
      await settled();
    },
    settled,
    read: (key) => inside(async (name) => (await chrome.storage.local.get(name))[name] as never, key as string),
    open: (screen) => page(`chrome-extension://${id}/${screen}`),
    visit: page,
  };
}

export { expect } from "@playwright/test";
