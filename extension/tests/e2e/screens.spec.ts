import { emptyRuleSet } from "../../src/core/types";
import { expect, test } from "./fixtures";
import { almostOver, blockedNow, hoursAround, rule, ruleSet } from "./rules";

/** Pictures of every screen, to be looked at by a person. */
for (const language of ["he", "en"] as const) {
  for (const colorScheme of ["light", "dark"] as const) {
    test(`pictures: ${language}, ${colorScheme}`, async ({ browser_: browser }) => {
      const he = language === "he";
      const shot = (name: string) => `pictures/${name}-${language}-${colorScheme}.png`;
      const half = almostOver(12 * 60);
      await browser.save({
        language,
        usage: half.usage,
        laptopRules: ruleSet(
          [
            rule({ id: "a", name: he ? "לילות" : "Nights", sites: ["facebook.com", "xn--6dbbec0c.co.il"], blockedHours: [hoursAround(-60, 400)] }),
            rule({ id: "b", limit: { minutes: 30, shared: true } }),
            rule({ id: "c", sites: ["xn--6dbbec0c.co.il"], enabled: false, blockedHours: [hoursAround(60, 90)] }),
          ],
          { dayStartMinute: half.laptopRules.dayStartMinute, sections: ["INSTAGRAM_REELS"] },
        ),
      });
      const page = await browser.context.newPage();
      await page.emulateMedia({ colorScheme });
      const show = async (screen: string, width: number, height: number) => {
        await page.setViewportSize({ width, height });
        await page.goto("about:blank");
        await page.goto(`chrome-extension://${browser.id}/${screen}`).catch(() => undefined);
        await page.evaluate(() => document.fonts.ready);
        await page.waitForTimeout(300);
        expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), `${screen} fits`).toBe(true);
      };

      await show("popup.html", 360, 520);
      await page.screenshot({ path: shot("popup") });
      await show("options.html", 1100, 900);
      await page.screenshot({ path: shot("settings"), fullPage: true });
      await show("options.html#rule/a", 1100, 900);
      await page.screenshot({ path: shot("editor"), fullPage: true });
      await show("options.html#rule/b", 420, 800);
      await page.screenshot({ path: shot("editor-narrow"), fullPage: true });
      await show("blocked.html#https://www.facebook.com/", 1280, 800);
      await page.screenshot({ path: shot("blocked") });
      await show("blocked.html#https://xn--6dbbec0c.co.il/", 1280, 800);
      await page.screenshot({ path: shot("blocked-hebrew-name") });
      await show("blocked.html#https://www.instagram.com/reels/", 1280, 800);
      await page.screenshot({ path: shot("blocked-reels") });
      await show("blocked.html#https://www.facebook.com/", 420, 760);
      await page.screenshot({ path: shot("blocked-narrow") });

      await browser.save({ on: false });
      await show("popup.html", 360, 320);
      await page.screenshot({ path: shot("popup-off") });
      await browser.save({ on: true, laptopRules: emptyRuleSet() });
      await show("popup.html", 360, 400);
      await page.screenshot({ path: shot("popup-empty") });
    });
  }
}

test("the block page names the time it opens", async ({ browser_: browser }) => {
  await browser.save({ laptopRules: ruleSet([blockedNow()]), language: "en" });
  const page = await browser.visit("https://instagram.com/");
  await expect(page.locator(".big-time")).toHaveText(/^\d\d:\d\d$/);
});
