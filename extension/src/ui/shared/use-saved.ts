import { useEffect, useState } from "preact/hooks";
import type { Saved } from "../../storage/keys";
import { onSaved, read } from "../../storage/store";

/** The saved values, kept up to date. null only until the first read. */
export function useSaved<K extends keyof Saved>(...keys: K[]): Pick<Saved, K> | null {
  const [saved, setSaved] = useState<Pick<Saved, K> | null>(null);
  useEffect(() => {
    const load = () => void read(...keys).then(setSaved);
    load();
    return onSaved((changed) => {
      if (changed.some((key) => (keys as string[]).includes(key))) load();
    });
  }, []);
  return saved;
}

export function useNow(everyMs: number): number {
  const [now, setNow] = useState(Date.now);
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), everyMs);
    return () => clearInterval(timer);
  }, [everyMs]);
  return now;
}
