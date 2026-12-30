import { useEffect, useState } from "preact/hooks";
import type { Policy } from "../../core/types";
import { missingAccess } from "../../storage/access";

/** Sites that Chrome doesn't let us block yet. Follows changes made in Chrome's own settings too. */
export function useMissingAccess(policy: Policy | null): string[] {
  const [missing, setMissing] = useState<string[]>([]);
  const list = policy && JSON.stringify([policy.rules.map((rule) => [rule.enabled, rule.sites]), policy.sections]);
  useEffect(() => {
    if (!policy) return;
    const check = () => void missingAccess(policy).then(setMissing);
    check();
    chrome.permissions.onAdded.addListener(check);
    chrome.permissions.onRemoved.addListener(check);
    return () => {
      chrome.permissions.onAdded.removeListener(check);
      chrome.permissions.onRemoved.removeListener(check);
    };
  }, [list]);
  return missing;
}
