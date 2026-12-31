import { expect, it } from "vitest";
import { readableName } from "../../src/text/readableName.ts";

/** The phone app takes out the same ones. */
const HIDDEN: [first: number, last: number][] = [
  [0x00ad, 0x00ad],
  [0x034f, 0x034f],
  [0x061c, 0x061c],
  [0x115f, 0x1160],
  [0x17b4, 0x17b5],
  [0x180b, 0x180f],
  [0x200b, 0x200f],
  [0x2028, 0x2029],
  [0x202a, 0x202e],
  [0x2060, 0x206f],
  [0x2800, 0x2800],
  [0x3164, 0x3164],
  [0xfe00, 0xfe0f],
  [0xfeff, 0xfeff],
  [0xffa0, 0xffa0],
  [0xfff0, 0xfff8],
  [0xe0000, 0xe0fff],
];

const hex = (code: number) => `U+${code.toString(16).toUpperCase().padStart(4, "0")}`;

it.each(HIDDEN.map(([first, last]) => ({ first, last, range: `${hex(first)} to ${hex(last)}` })))(
  "takes out $range",
  ({ first, last }) => {
    for (let code = first; code <= last; code++) {
      const shown = readableName(`a${String.fromCodePoint(code)}b`, 100);
      // The two line separators count as spaces, so that the words around them stay apart.
      expect(shown, hex(code)).toBe(code === 0x2028 || code === 0x2029 ? "a b" : "ab");
    }
  },
);

it("keeps the visible neighbours of what it takes out", () => {
  for (const code of [0x00ac, 0x00ae, 0x115e, 0x1161, 0x17b3, 0x17b6, 0x27ff, 0x2801, 0x3163, 0x3165, 0xfe10, 0xfffc]) {
    const name = `a${String.fromCodePoint(code)}b`;
    expect(readableName(name, 100), hex(code)).toBe(name);
  }
});
