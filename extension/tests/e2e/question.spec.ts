import { execFileSync } from "node:child_process";
import { mkdirSync } from "node:fs";
import { expect, test } from "./fixtures";

/**
 * Chrome's own "allow access?" question is a window outside the page, so only a real keyboard can answer it.
 * Needs a screen and xdotool: run with `npm run test:question`.
 */
test.use({ build: "dist", window_: true });
test.skip(!process.env.QUESTION, "needs a screen");

const press = (...keys: string[]) => keys.forEach((key) => execFileSync("xdotool", ["key", "--delay", "150", key]));

test("a site is blocked after Allow, and not before", async ({ browser_: browser }) => {
  await browser.save({ language: "en" });
  const page = await browser.open("options.html#new");
  await page.getByLabel("Sites").fill("instagram.com");
  await page.getByRole("switch", { name: "Daily limit" }).click();
  await page.getByLabel("minutes a day").fill("0");
  await page.getByRole("button", { name: "Save rule" }).click();
  await page.waitForTimeout(2_000);
  mkdirSync("pictures", { recursive: true });
  execFileSync("import", ["-window", "root", "pictures/question.png"]);

  // Which button has the focus differs between systems. A "Deny" is safe: the page offers to ask again.
  const granted = () => page.evaluate(() => chrome.permissions.contains({ origins: ["*://*.instagram.com/*"] }));
  for (const keys of [["Return"], ["Tab", "Return"], ["Tab", "Tab", "Return"], ["shift+Tab", "Return"]]) {
    press(...keys);
    await page.waitForTimeout(1_000);
    console.log(keys.join(" "), "gives", await granted());
    if (await granted()) break;
    await expect(page.getByText("1 site isn't blocked yet")).toBeVisible();
    await page.getByRole("button", { name: "Approve" }).click();
    await page.waitForTimeout(2_000);
  }
  expect(await granted()).toBe(true);
  await expect(page.locator(".rule-status")).toHaveText("Always blocked");
  await expect(await browser.visit("https://www.instagram.com/")).toHaveURL(/blocked\.html/);
});
