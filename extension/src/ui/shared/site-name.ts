import { decodeLabel } from "./punycode";

/** "xn--…" is how browsers store Hebrew addresses. People should see the Hebrew. */
export const siteName = (site: string): string =>
  site
    .split(".")
    .map((label) => (label.startsWith("xn--") ? decodeLabel(label.slice(4)) ?? label : label))
    .join(".");
