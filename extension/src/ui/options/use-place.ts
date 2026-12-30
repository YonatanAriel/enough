import { useEffect, useState } from "preact/hooks";

/** What the page shows: the lists, a new rule, or one rule. Kept in the address so links can point at it. */
export type Place = { kind: "lists" } | { kind: "new" } | { kind: "rule"; id: string };

export function usePlace(): [Place, (hash: string) => void] {
  const [place, setPlace] = useState(() => readPlace(location.hash));
  useEffect(() => {
    const follow = () => {
      setPlace(readPlace(location.hash));
      scrollTo(0, 0);
    };
    addEventListener("hashchange", follow);
    return () => removeEventListener("hashchange", follow);
  }, []);
  return [place, (hash) => (location.hash = hash)];
}

export function readPlace(hash: string): Place {
  if (hash === "#new") return { kind: "new" };
  if (hash.startsWith("#rule/")) return { kind: "rule", id: hash.slice("#rule/".length) };
  return { kind: "lists" };
}
