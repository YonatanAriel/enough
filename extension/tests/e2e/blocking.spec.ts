import { expect, test } from "./fixtures";
import { almostOver, blockedNow, rule, ruleSet } from "./rules";

const blockPage = /^chrome-extension:\/\/.*\/blocked\.html/;

test("a blocked site never loads, however it is opened", async ({ browser_: browser, web }) => {
  await browser.save({ laptopRules: ruleSet([blockedNow()]) });

  for (const address of ["https://www.instagram.com/", "https://instagram.com/p/1?a=b#c", "http://instagram.com/", "https://m.instagram.com/x", "https://instagram.com./"]) {
    const page = await browser.visit(address);
    await expect(page, address).toHaveURL(blockPage);
    await expect(page.locator("h1")).toContainText("instagram.com");
    await page.close();
  }
  const links = await browser.visit("https://example.com/links");
  await links.click("#site");
  await expect(links).toHaveURL(blockPage);
  await links.goBack();
  await expect(links).toHaveURL("https://example.com/links");

  const popup = await browser.visit("https://example.com/");
  const [opened] = await Promise.all([browser.context.waitForEvent("page"), popup.evaluate(() => void window.open("https://instagram.com/new"))]);
  await expect(opened).toHaveURL(blockPage);

  expect(web.visits.filter((visit) => visit.includes("instagram.com") && !visit.endsWith("/embed"))).toEqual([]);
});

test("other sites and look-alikes stay open", async ({ browser_: browser }) => {
  await browser.save({ laptopRules: ruleSet([blockedNow()]) });
  for (const host of ["example.com", "notinstagram.com", "instagram.com.example.com"]) {
    const page = await browser.visit(`https://${host}/`);
    await expect(page).toHaveTitle(`${host}/`);
  }
});

test("open tabs are blocked the moment a rule starts, and Back doesn't bring them back", async ({ browser_: browser }) => {
  const first = await browser.visit("https://www.instagram.com/one");
  const second = await browser.visit("https://www.instagram.com/two");
  await browser.save({ laptopRules: ruleSet([blockedNow()]) });
  await expect(first).toHaveURL(blockPage);
  await expect(second).toHaveURL(blockPage);
  await second.goBack().catch(() => undefined);
  await expect(second).toHaveURL(blockPage);
});

test("time runs out while the site is in use", async ({ browser_: browser }) => {
  await browser.save(almostOver(6));
  const page = await browser.visit("https://www.instagram.com/");
  await expect(page).toHaveTitle("www.instagram.com/");
  await page.waitForTimeout(2_500);
  await expect(page).toHaveTitle("www.instagram.com/");
  await expect(page).toHaveURL(blockPage, { timeout: 12_000 });
  const again = await browser.visit("https://instagram.com/again");
  await expect(again).toHaveURL(blockPage);
});

test("a page that the site built by itself is blocked too", async ({ browser_: browser }) => {
  const site = await browser.visit("https://www.instagram.com/");
  const [built] = await Promise.all([
    browser.context.waitForEvent("page"),
    site.evaluate(() => void window.open(URL.createObjectURL(new Blob(["<h1>built</h1>"], { type: "text/html" })))),
  ]);
  await expect(built.locator("h1")).toHaveText("built");
  await browser.save({ laptopRules: ruleSet([blockedNow()]) });
  await expect(built).toHaveURL(blockPage);
});

test("a silent video counts as use when nobody touches the computer, and a still page doesn't", async ({ browser_: browser }) => {
  const site = await browser.visit("https://www.instagram.com/");
  // Two quiet minutes are too long for a test, so Chrome's clock of quiet time is replaced. The video is real.
  await (await browser.worker()).evaluate(() => {
    chrome.idle.queryState = (async (seconds: number) => (seconds > 120 ? "active" : "idle")) as never;
  });
  const counted = async () => {
    await (await browser.worker()).evaluate(() => chrome.storage.local.set({ nudge: Date.now() }));
    await site.waitForTimeout(300);
    return (await browser.worker()).evaluate(async () => JSON.stringify(await chrome.storage.session.get(null)));
  };
  await (await browser.worker()).evaluate((laptopRules) => chrome.storage.local.set({ laptopRules }), ruleSet([rule({ limit: { minutes: 30, shared: true } })]));
  await site.bringToFront();
  expect(await counted()).not.toContain("instagram.com");

  await site.evaluate(async () => {
    const canvas = document.createElement("canvas");
    const pen = canvas.getContext("2d")!;
    setInterval(() => pen.fillRect(Math.random() * 300, 0, 9, 99), 50);
    const video = Object.assign(document.createElement("video"), { muted: true, srcObject: canvas.captureStream() });
    document.body.append(video);
    await video.play();
  });
  await expect.poll(counted).toContain("instagram.com");
});

test("time doesn't run while another tab is in front", async ({ browser_: browser }) => {
  await browser.save(almostOver(5));
  const site = await browser.visit("https://www.instagram.com/");
  const other = await browser.visit("https://example.com/");
  await other.bringToFront();
  await other.waitForTimeout(8_000);
  await expect(site).toHaveURL("https://www.instagram.com/");
});

test("one warning appears when the last minute begins", async ({ browser_: browser }) => {
  await browser.save({ ...almostOver(64), language: "en" });
  const page = await browser.visit("https://www.instagram.com/");
  const pill = page.getByRole("status");
  await expect(pill).toHaveText("One minute left on instagram.com", { timeout: 12_000 });
  await page.screenshot({ path: "pictures/warning-en.png" });
  await expect(pill).toHaveCount(0, { timeout: 6_000 });
  await page.waitForTimeout(3_000);
  await expect(pill).toHaveCount(0);
});

test("Reels are blocked inside a page that never reloads, and a single Reel stays open", async ({ browser_: browser }) => {
  await browser.save({ laptopRules: ruleSet([], { sections: ["INSTAGRAM_REELS"] }) });
  const page = await browser.visit("https://www.instagram.com/");
  await page.evaluate(() => history.pushState({}, "", "/reel/abc/"));
  await page.waitForTimeout(700);
  await expect(page).toHaveURL("https://www.instagram.com/reel/abc/");
  await page.evaluate(() => history.pushState({}, "", "/reels/def/"));
  await expect(page).toHaveURL(blockPage);
  await page.click(".main-button");
  await expect(page).toHaveURL("https://www.instagram.com/");

  const direct = await browser.visit("https://www.instagram.com/reels/");
  await expect(direct).toHaveURL(blockPage);
});

test("a site that answers from its own worker is blocked too", async ({ browser_: browser }) => {
  const page = await browser.visit("https://www.youtube.com/worker");
  await expect(page).toHaveTitle("ready");
  await page.goto("https://www.youtube.com/any");
  await expect(page).toHaveTitle("from worker");
  await page.goto("https://example.com/");
  await browser.save({ laptopRules: ruleSet([{ ...blockedNow(), sites: ["youtube.com"] }]) });
  const again = await browser.visit("https://www.youtube.com/any");
  await expect(again).toHaveURL(blockPage);
});

test("blocking works while the extension's worker is stopped", async ({ browser_: browser }) => {
  await browser.save({ laptopRules: ruleSet([blockedNow()]) });
  await expect(await browser.visit("https://instagram.com/")).toHaveURL(blockPage);

  // A mark in the worker's memory is lost only when Chrome really stops it.
  await (await browser.worker()).evaluate(() => void Object.assign(globalThis, { mark: true }));
  // An empty page, because a page of the extension would wake the worker again.
  const tools = await browser.context.newCDPSession(await browser.context.newPage());
  const workers = async () => {
    const { targetInfos } = await tools.send("Target.getTargets");
    return targetInfos.filter(({ type, url }) => type === "service_worker" && url.includes(browser.id)).map(({ targetId }) => targetId);
  };
  for (const targetId of await workers()) await tools.send("Target.closeTarget", { targetId });
  await expect.poll(workers).toEqual([]);

  await expect(await browser.visit("https://instagram.com/after")).toHaveURL(blockPage);
  expect(await (await browser.worker()).evaluate(() => "mark" in globalThis)).toBe(false);
});

test("rules and use survive a restart of Chrome", async ({ browser_: browser }) => {
  await browser.save(almostOver(0));
  await expect(await browser.visit("https://instagram.com/")).toHaveURL(blockPage);
  const next = await browser.restart();
  await expect(await next.visit("https://instagram.com/")).toHaveURL(blockPage);
});

test("a disabled rule blocks nothing", async ({ browser_: browser }) => {
  await browser.save({ laptopRules: ruleSet([rule({ enabled: false, limit: { minutes: 0, shared: true } })]) });
  await expect(await browser.visit("https://instagram.com/")).toHaveTitle("instagram.com/");
});

test("twenty visits in a row, none gets through", async ({ browser_: browser, web }) => {
  await browser.save({ laptopRules: ruleSet([blockedNow()]) });
  const page = await browser.visit("https://example.com/");
  for (let visit = 0; visit < 20; visit++) {
    await page.goto(`https://instagram.com/${visit}`).catch(() => undefined);
    await expect(page).toHaveURL(blockPage);
  }
  expect(web.visits.filter((visit) => visit.includes("instagram"))).toEqual([]);
});

test("a page that never finishes loading can't stop the blocking", async ({ browser_: browser }) => {
  await browser.save(almostOver(63));
  const page = await browser.context.newPage();
  await page.goto("https://www.instagram.com/endless", { waitUntil: "commit" });
  await page.waitForTimeout(6_000);
  await browser.save({ laptopRules: ruleSet([{ ...blockedNow(), sites: ["facebook.com"] }]) });
  await expect(await browser.visit("https://facebook.com/")).toHaveURL(blockPage);
});

test("a very long made-up name doesn't freeze the block page", async ({ browser_: browser }) => {
  await browser.save({ laptopRules: ruleSet([blockedNow()]) });
  const page = await browser.visit("https://example.com/");
  await page.evaluate(() => void (location.href = `https://xn--${"9".repeat(310)}b.instagram.com/`)).catch(() => undefined);
  await expect(page.locator("h1")).toContainText("instagram.com");
});
