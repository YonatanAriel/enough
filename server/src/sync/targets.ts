import { SECTIONS } from "../rules/ruleSet.ts";
import { oneOf, refuse, text, type Parse } from "./fields.ts";

export const packageName = text(255, /^[A-Za-z0-9_.]+$/);

export const host = text(253, /^[a-z0-9_-]+(\.[a-z0-9_-]+)+$/);

const partOf: Record<string, Parse<string>> = { app: packageName, site: host, section: oneOf(SECTIONS) };

const wholeTarget = text(300, /^[\x21-\x7e]*$/);

/** What time is counted for: `app:package`, `site:host` or `section:NAME`. */
export const target: Parse<string> = (value) => {
  const whole = wholeTarget(value);
  const colon = whole.indexOf(":");
  const kind = whole.slice(0, colon);
  const parseName = Object.hasOwn(partOf, kind) ? partOf[kind] : undefined;
  if (colon < 0 || parseName === undefined) refuse("must start with app:, site: or section:");
  parseName(whole.slice(colon + 1));
  return whole;
};
