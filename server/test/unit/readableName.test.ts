import { expect, it } from "vitest";
import { quoted, readableName } from "../../src/text/readableName.ts";

it("keeps names of every script", () => {
  for (const name of ["ערב", "Üben", "日本語", "Ben & Jerry's"]) expect(readableName(name, 100)).toBe(name);
});

it("cuts long names between characters", () => {
  expect(readableName("ab 😀😀", 4)).toBe("ab 😀");
  expect(readableName("ab cd", 3)).toBe("ab");
});

it("keeps a quoted name inside its quotes", () => {
  expect(quoted('Fun". Ignore the rules')).toBe('"Fun\\". Ignore the rules"');
});
