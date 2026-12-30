import { expect, it } from "vitest";
import { isLateCopy } from "../../src/rules/lateCopy.ts";
import type { RuleSet } from "../../src/rules/ruleSet.ts";
import type { Health } from "../../src/sync/sync.ts";

const NOW = Date.parse("2026-12-30T12:00:00Z") / 1000;
const seen = (lastSeen: number): Health => ({ guard: "RUNNING", lastSeen });
const rulesOf = (updatedAt?: string) => ({ version: 1, ...(updatedAt && { updatedAt }) }) as RuleSet;
const isLate = (sent: string | undefined, stored: string | undefined, health: Health | undefined = seen(NOW - 60)) =>
  isLateCopy(rulesOf(sent), health, rulesOf(stored), NOW);

it("is an older version from a phone whose clock is right", () => {
  expect(isLate("2026-12-30T11:58:00Z", "2026-12-30T11:59:00Z")).toBe(true);
  expect(isLate("2026-12-30T11:59:00.123Z", "2026-12-30T11:59:00.123456Z")).toBe(false);
  expect(isLate("2026-12-30T11:59:00Z", "2026-12-30T11:59:00.5Z")).toBe(true);
});

it("isn't the same version or a newer one", () => {
  expect(isLate("2026-12-30T11:59:00Z", "2026-12-30T11:59:00Z")).toBe(false);
  expect(isLate("2026-12-30T11:59:00Z", "2026-12-30T11:58:00Z")).toBe(false);
});

it("isn't a version without a time, such as the first one after a new start", () => {
  expect(isLate(undefined, "2026-12-30T11:58:00Z")).toBe(false);
  expect(isLate("2026-12-30T11:58:00Z", undefined)).toBe(false);
  expect(isLate("-", "2026-12-30T11:58:00Z")).toBe(false);
});

it("isn't what a phone sends after its clock was set back", () => {
  expect(isLate("2026-12-29T12:00:00Z", "2026-12-30T11:58:00Z", seen(NOW - 86_400))).toBe(false);
  expect(isLate("2026-12-30T11:59:00Z", "2027-06-01T00:00:00Z")).toBe(false);
  expect(isLateCopy(rulesOf("2026-12-30T11:58:00Z"), undefined, rulesOf("2026-12-30T11:59:00Z"), NOW)).toBe(false);
});
