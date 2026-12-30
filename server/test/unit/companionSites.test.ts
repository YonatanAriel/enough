import { readFileSync } from "node:fs";
import { expect, it } from "vitest";
import { companionSitesOf } from "../../src/rules/companionSites.ts";

const KOTLIN_FILE = new URL("../../../core/src/main/kotlin/enough/core/web/CompanionSites.kt", import.meta.url);

it("knows the same sites as the phone app", () => {
  const entries = [...readFileSync(KOTLIN_FILE, "utf8").matchAll(/"([^"]+)" to setOf\(([^)]*)\)/g)];
  expect(entries.length).toBeGreaterThan(10);
  for (const [, app = "", sites = ""] of entries) {
    expect(companionSitesOf(app), app).toEqual([...sites.matchAll(/"([^"]+)"/g)].map(([, site]) => site));
  }
  const ours = readFileSync(new URL("../../src/rules/companionSites.ts", import.meta.url), "utf8");
  expect([...ours.matchAll(/^ {2}"[^"]+": \[/gm)]).toHaveLength(entries.length);
});

it("knows nothing about other names", () => {
  expect(companionSitesOf("com.example")).toEqual([]);
  expect(companionSitesOf("constructor")).toEqual([]);
});
