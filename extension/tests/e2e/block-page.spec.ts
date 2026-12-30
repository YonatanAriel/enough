import { expect, test } from "./fixtures";
import { blockedNow, ruleSet } from "./rules";

test("a website can't use the block page for its own address", async ({ browser_: browser }) => {
  await browser.save({ laptopRules: ruleSet([blockedNow()]), language: "en" });
  for (const hash of ["https://evil.example/", "javascript:alert(1)", "data:text/html,x", "", "https://instagram.com@evil.example/"]) {
    const page = await browser.open(`blocked.html#${hash}`);
    await expect(page.locator("h1")).toHaveText("Nothing is blocked here");
    await expect(page.locator("a")).toHaveCount(0);
    await page.close();
  }
});

test("a website can't put the block page in a frame", async ({ browser_: browser }) => {
  const page = await browser.visit("https://evil.example/");
  await page.evaluate((address) => {
    const frame = document.createElement("iframe");
    frame.src = address;
    document.body.append(frame);
  }, `chrome-extension://${browser.id}/blocked.html#https://instagram.com/`);
  await page.waitForTimeout(1_000);
  // Chrome puts its own "blocked" page in the frame, which has a heading too. Ours must not be there.
  const [frame] = page.frames().slice(1);
  expect(await frame!.locator(".blocked, .blocked-text").count()).toBe(0);
  expect(await frame!.locator("body").innerText()).not.toContain("instagram.com");
});

test("other screens can't be opened by a website", async ({ browser_: browser }) => {
  const page = await browser.visit("https://evil.example/");
  await page.evaluate((address) => void (location.href = address), `chrome-extension://${browser.id}/options.html`);
  await page.waitForTimeout(1_000);
  expect(await page.locator(".options").count()).toBe(0);
});

test("the clean tab button leaves the block page", async ({ browser_: browser }) => {
  await browser.save({ laptopRules: ruleSet([blockedNow()]) });
  const page = await browser.visit("https://instagram.com/");
  await page.click(".main-button");
  await expect(page).not.toHaveURL(/blocked\.html/);
});

test("an old block that is over offers the way on, and doesn't go there by itself", async ({ browser_: browser }) => {
  await browser.save({ laptopRules: ruleSet([{ ...blockedNow(), blockedHours: undefined, limit: { minutes: 30, shared: true } }]) });
  const page = await browser.open("blocked.html#https://www.instagram.com/direct");
  await page.click(".blocked-text a");
  await expect(page).toHaveURL("https://www.instagram.com/direct");
});
