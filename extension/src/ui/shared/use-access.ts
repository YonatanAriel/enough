import { useEffect, useState } from "preact/hooks";
import { missingAccess } from "../../storage/access";

/** Sites that Chrome doesn't let us block yet. Follows changes made in Chrome's own settings too. */
export function useMissingAccess(sites: string[]): string[] {
  const [missing, setMissing] = useState<string[]>([]);
  const list = sites.join();
  useEffect(() => {
    const check = () => void missingAccess(sites).then(setMissing);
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
