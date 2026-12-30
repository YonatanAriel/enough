import { describe, expect, it } from "vitest";
import { dayBand } from "../../src/core/day-band";
import { messagesFor } from "../../src/i18n";
import { clockOf, durationText, momentText, readClock } from "../../src/i18n/format";
import { siteName } from "../../src/site-name/site-name";
import { at, EVERY_DAY, facts, rule, used } from "./helpers";

const he = messagesFor("he");
const en = messagesFor("en");

it.each([["7", 420], ["07", 420], ["730", 450], ["7:30", 450], ["23.59", 1439], ["0000", 0]])("reads the time %s", (text, minute) =>
  expect(readClock(text)).toBe(minute),
);
it.each(["", "24:00", "7:60", "abc", "12345", "-1"])("refuses the time %j", (text) => expect(readClock(text)).toBeNull());

it("names the day only when the time alone is not clear", () => {
  const now = at("2027-01-03 22:00");
  expect(momentText(at("2027-01-04 07:00"), now, he)).toBe("07:00");
  expect(momentText(at("2027-01-05 07:00"), now, he)).toBe("יום שלישי 07:00");
  expect(momentText(at("2027-01-05 07:00"), now, en)).toBe("Tuesday at 07:00");
  expect(clockOf(now)).toBe("22:00");
});

it("rounds the time left up", () => {
  expect(durationText(1, en)).toBe("1 min");
  expect(durationText(3600, en)).toBe("1 h");
  expect(durationText(4800, he)).toBe("1:20 שע׳");
  expect(durationText(-5, en)).toBe("0 min");
});

describe("siteName", () => {
  it("shows Hebrew addresses in Hebrew", () => expect(siteName("xn--6dbbec0c.co.il")).toBe("\u202Aדוגמה.co.il\u202C"));
  it("keeps look-alike letters visible as code", () => expect(siteName("xn--80ak6aa92e.com")).toBe("xn--80ak6aa92e.com"));
  it.each(["xn--!!!.com", `xn--${"9".repeat(400)}b.com`, `xn--${"9".repeat(306)}a.com`, `xn--${"9".repeat(58)}b.com`])("survives nonsense", (site) =>
    expect(siteName(site)).toBe(site),
  );
});

it("has every text in both languages, none of them empty", () => {
  const texts = (value: unknown): unknown[] => (typeof value === "object" && value ? Object.values(value).flatMap(texts) : [value]);
  for (const messages of [he, en]) expect(texts(messages).every((text) => typeof text === "function" || text !== "")).toBe(true);
});

it("draws the owner's day from their own start", () => {
  const night = rule({ blockedHours: [{ days: EVERY_DAY, startMinute: 22 * 60, endMinute: 7 * 60 }] });
  const band = dayBand(facts("2027-01-03 15:00", [night], used("2027-01-03 09:00", "example.com", 15), { dayStartMinute: 180 }));
  expect(band.now).toBe(0.5);
  expect(band.blocked.map(({ from, to }) => [from * 24, to * 24].map((hour) => Math.round(hour * 100) / 100))).toEqual([[0, 4], [19, 24]]);
  expect(band.used).toEqual([{ from: 0.25, width: 1 / 96, level: 1 }]);
  expect(band.ticks.map(({ minute }) => minute)).toEqual([360, 720, 1080, 0]);
});
