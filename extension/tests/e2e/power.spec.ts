import { expect, test } from "./fixtures";
import { blockedNow, ruleSet } from "./rules";

const blockPage = /blocked\.html/;

test("one click turns blocking off, it stays off, and one click turns it on", async ({ browser_: browser }) => {
  await browser.save({ laptopRules: ruleSet([blockedNow()]), language: "en" });
  const site = await browser.visit("https://instagram.com/");
  await expect(site).toHaveURL(blockPage);

  const popup = await browser.open("popup.html");
  await popup.getByRole("switch", { name: "Blocking is on" }).click();
  await expect(popup.getByText("Blocking is off")).toBeVisible();
  await browser.settled();
  await expect(await browser.visit("https://instagram.com/off")).toHaveTitle("instagram.com/off");
  // The block page that was open says so and waits; it doesn't jump back by itself.
  await expect(site.locator("h1")).toHaveText("instagram.com isn't blocked now");
  expect(await (await browser.worker()).evaluate(() => chrome.action.getBadgeText({}))).toBe("off");

  const next = await browser.restart();
  const open = await next.visit("https://instagram.com/still-off");
  await expect(open).toHaveTitle("instagram.com/still-off");
  const again = await next.open("popup.html");
  await again.getByRole("switch").click();
  await expect(open).toHaveURL(blockPage);
});

test("nothing is counted while it is off", async ({ browser_: browser }) => {
  await browser.save({ on: false, laptopRules: ruleSet([{ ...blockedNow(), blockedHours: undefined, limit: { minutes: 30, shared: true } }]) });
  const site = await browser.visit("https://instagram.com/");
  await site.waitForTimeout(3_000);
  await (await browser.visit("https://example.com/")).waitForTimeout(500);
  expect((await browser.read("usage")) ?? {}).toEqual({});
});
