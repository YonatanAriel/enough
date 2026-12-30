import { useEffect, useState } from "preact/hooks";
import { blockOf, type Facts } from "../../core/decide";
import { sectionOf } from "../../core/sections";
import { siteCovers } from "../../core/sites";
import { ask } from "../../messages";
import type { Target } from "./target";

const RETURNED_AT = "returned-at";
const TOO_SOON_MS = 5_000;

/**
 * Chrome can still hold an old block for a moment, for example when it opens in the morning and
 * last night's hours are over. Then this page goes straight on to the site, once.
 */
export function useGate(target: Target | null, facts: Facts | null, on: boolean): boolean {
  const [fresh, setFresh] = useState(false);
  const [settled, setSettled] = useState(false);

  useEffect(() => {
    ask("look").catch(console.error).finally(() => setFresh(true));
  }, []);

  useEffect(() => {
    if (!fresh || !facts || settled) return;
    if (target && isKnown(target, facts) && (!on || !blockOf(target.page, facts)) && mayReturn()) {
      sessionStorage.setItem(RETURNED_AT, String(Date.now()));
      location.replace(target.address);
      return;
    }
    setSettled(true);
  }, [fresh, facts !== null, settled]);

  return settled;
}

/** Only sites from the owner's own rules may be opened from here. */
export function isKnown({ page }: Target, { policy }: Facts): boolean {
  const section = sectionOf(page);
  return (
    policy.rules.some((rule) => rule.sites.some((site) => siteCovers(site, page.host))) ||
    (section !== undefined && policy.sections.includes(section.id))
  );
}

const mayReturn = () => Date.now() - Number(sessionStorage.getItem(RETURNED_AT) ?? 0) > TOO_SOON_MS;
