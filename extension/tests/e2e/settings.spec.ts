import { expect, test } from "./fixtures";
import { ruleSet } from "./rules";

test("a rule is made, edited, deleted and brought back", async ({ browser_: browser }) => {
  await browser.save({ language: "en" });
  const page = await browser.open("options.html");
  await page.getByRole("button", { name: "Add a rule" }).click();

  await page.getByRole("button", { name: "Save rule" }).click();
  await expect(page.getByRole("alert")).toHaveText("Add at least one site.");
  await page.getByLabel("Sites").fill("co.il");
  await page.keyboard.press("Enter");
  await expect(page.getByRole("alert")).toContainText("Type the full address");
  await page.getByLabel("Sites").fill("https://www.Instagram.com/explore facebook.com");
  await page.keyboard.press("Enter");
  await expect(page.locator(".site-chips li")).toHaveCount(2);
  await page.getByRole("button", { name: "Save rule" }).click();
  await expect(page.getByRole("alert")).toContainText("Turn on a daily limit");

  await page.getByRole("switch", { name: "Daily limit" }).click();
  await page.getByLabel("minutes a day").fill("0");
  await page.getByRole("switch", { name: "Blocked hours" }).click();
  await page.getByRole("button", { name: "Save rule" }).click();
  await expect(page.getByRole("alert")).toContainText("at least one day");
  await page.getByRole("button", { name: "Sunday" }).click();
  await page.getByLabel("From").fill("2130");
  await page.getByLabel("From").blur();
  await expect(page.getByLabel("From")).toHaveValue("21:30");
  await page.getByRole("button", { name: "Save rule" }).click();

  await expect(page.locator(".rule-name")).toHaveText("instagram.com, facebook.com");
  await expect(page.locator(".rule-status")).toHaveText("Always blocked");
  await expect(await browser.visit("https://facebook.com/")).toHaveURL(/blocked\.html/);

  await page.bringToFront();
  await page.getByRole("button", { name: "Edit" }).click();
  await page.getByLabel("Name (optional)").fill("Evening");
  await page.getByLabel("minutes a day").fill("45");
  await page.getByRole("button", { name: "Save rule" }).click();
  await expect(page.locator(".rule-status")).toHaveText("45 min left today");
  await browser.settled();
  await expect(await browser.visit("https://facebook.com/")).toHaveTitle("facebook.com/");

  await page.bringToFront();
  await page.getByRole("button", { name: "Edit" }).click();
  await page.getByRole("button", { name: "Delete rule" }).click();
  await expect(page.locator(".rule-item")).toHaveCount(0);
  await page.getByRole("button", { name: "Undo" }).click();
  await expect(page.locator(".rule-name")).toHaveText("Evening");
});

test("the handles on the day line set the hours", async ({ browser_: browser }) => {
  await browser.save({ language: "en" });
  const page = await browser.open("options.html#new");
  await page.getByRole("switch", { name: "Blocked hours" }).click();
  const track = (await page.locator(".hours-band .day-band-track").boundingBox())!;
  const handle = (await page.locator(".hours-handle").first().boundingBox())!;
  await page.mouse.move(handle.x + handle.width / 2, handle.y + 20);
  await page.mouse.down();
  await page.mouse.move(track.x + track.width / 2, handle.y + 20, { steps: 5 });
  await page.mouse.up();
  await expect(page.getByLabel("From")).toHaveValue("12:00");
});

test("the language changes everywhere at once", async ({ browser_: browser }) => {
  const page = await browser.open("options.html");
  await expect(page.locator("html")).toHaveAttribute("dir", "rtl");
  await expect(page.locator("h1")).toHaveText("כללים");
  await page.getByRole("button", { name: "English" }).click();
  await expect(page.locator("html")).toHaveAttribute("dir", "ltr");
  await expect(page.locator("h1")).toHaveText("Rules");
});

test("the day start snaps to a quarter hour", async ({ browser_: browser }) => {
  await browser.save({ language: "en", laptopRules: ruleSet([]) });
  const page = await browser.open("options.html");
  await page.getByLabel("A new day starts at").fill("3:07");
  await page.getByLabel("A new day starts at").blur();
  await expect(page.getByLabel("A new day starts at")).toHaveValue("03:00");
  expect((await browser.read("laptopRules")).dayStartMinute).toBe(180);
});
