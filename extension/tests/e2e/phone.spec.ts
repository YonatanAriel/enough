import type { Page } from "@playwright/test";
import { expect, test } from "./fixtures";
import { blockedNow, ruleSet } from "./rules";

const connect = async (page: Page, address: string, key: string) => {
  await page.getByLabel("Server address").fill(address);
  await page.getByLabel("Key for this computer").fill(key);
  await page.getByRole("button", { name: "Connect" }).click();
};

test("the phone's rules arrive, stay when the server is down, and leave on disconnect", async ({ browser_: browser, web }) => {
  web.rules.body = { ...ruleSet([{ ...blockedNow(), name: "Evening" }]), futureField: 1 };
  await browser.save({ language: "en" });
  const page = await browser.open("options.html");

  await connect(page, "http://server.example", "right-key");
  await expect(page.getByRole("alert")).toHaveText("Type an address that starts with https://");
  await connect(page, "https://server.example", "wrong-key");
  await expect(page.getByRole("alert")).toContainText("refused the key");
  await connect(page, "https://server.example", "right-key");
  await expect(page.getByText("Connected to server.example")).toBeVisible();
  await expect(page.locator(".rule-item")).toContainText("From your phone");
  await expect(page.getByRole("button", { name: "Edit" })).toHaveCount(0);
  await expect(await browser.visit("https://instagram.com/")).toHaveURL(/blocked\.html/);

  await page.bringToFront();
  web.rules.down = true;
  await page.getByRole("button", { name: "Check now" }).click();
  await expect(page.getByRole("alert")).toContainText("didn't answer");
  await expect(await browser.visit("https://instagram.com/")).toHaveURL(/blocked\.html/);

  await page.bringToFront();
  web.rules.down = false;
  web.rules.body = { ...ruleSet([blockedNow()]), version: 2 };
  await page.getByRole("button", { name: "Check now" }).click();
  await expect(page.getByRole("alert")).toContainText("newer than this extension");
  await expect(page.locator(".rule-item")).toHaveCount(1);

  web.rules.body = ruleSet([blockedNow()], { paused: true });
  await page.getByRole("button", { name: "Check now" }).click();
  await expect(page.getByText("Blocking is off on the phone")).toBeVisible();
  // The page shows the news a moment before the worker has passed it on to Chrome, so try again for a while.
  await expect(async () => expect(await (await browser.visit("https://instagram.com/")).title()).toBe("instagram.com/")).toPass({ timeout: 8_000 });

  await page.bringToFront();
  await page.getByRole("button", { name: "Disconnect" }).click();
  await expect(page.getByLabel("Server address")).toBeVisible();
  expect(await browser.read("phoneKey")).toBeNull();
});
