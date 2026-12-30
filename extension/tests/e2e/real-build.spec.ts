import { expect, test } from "./fixtures";
import { blockedNow, ruleSet } from "./rules";

test.use({ build: "dist" });

test("starts with access to nothing, and says so when a site isn't approved yet", async ({ browser_: browser }) => {
  const settings = await browser.open("options.html");
  const access = await settings.evaluate(() => chrome.permissions.getAll());
  expect(access.origins).toEqual([]);
  expect(access.permissions?.sort()).toEqual(["alarms", "declarativeNetRequestWithHostAccess", "idle", "scripting", "storage"]);

  await browser.visit("https://private.example/secret");
  const seen = await settings.evaluate(async () => (await chrome.tabs.query({})).map((tab) => tab.url).filter(Boolean));
  expect(seen.filter((address) => !address!.startsWith("chrome-extension:"))).toEqual([]);

  await browser.save({ laptopRules: ruleSet([blockedNow()]), language: "en" });
  const popup = await browser.open("popup.html");
  await expect(popup.getByText("1 site isn't blocked yet. Chrome needs your approval.")).toBeVisible();
  expect(await (await browser.worker()).evaluate(() => chrome.action.getBadgeText({}))).toBe("!");
});

test("is allowed to ask Chrome for the sites it needs", async ({ browser_: browser }) => {
  const settings = await browser.open("options.html");
  // Chrome refuses at once when the manifest doesn't cover a pattern. Asking for real would open its question.
  for (const pattern of ["*://*.instagram.com/*", "https://server.example/*", "http://localhost/*"]) {
    const answer = await settings.evaluate((origin) => chrome.permissions.remove({ origins: [origin] }).catch(String), pattern);
    expect(String(answer)).not.toContain("manifest");
  }
});
