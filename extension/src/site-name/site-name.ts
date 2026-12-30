import { decodeLabel } from "./punycode";

/** Invisible marks. Without them Hebrew text turns "דוגמה.co.il" around. */
const LEFT_TO_RIGHT = "\u2066";
const END = "\u2069";

/** "xn--…" is how browsers store Hebrew addresses. People should see the Hebrew. */
export function siteName(site: string): string {
  const name = site
    .split(".")
    .map((label) => (label.startsWith("xn--") ? decodeLabel(label.slice(4)) ?? label : label))
    .join(".");
  return name === site ? site : LEFT_TO_RIGHT + name + END;
}
