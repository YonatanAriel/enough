import { savedDefaults, type Counting, type Saved } from "./keys";

/** Reads the asked-for values, with the default for each one that was never saved. */
export async function read<K extends keyof Saved>(...keys: K[]): Promise<Pick<Saved, K>> {
  const defaults = savedDefaults();
  const stored = await chrome.storage.local.get<Partial<Saved>>(keys);
  return Object.fromEntries(keys.map((key) => [key, stored[key] ?? defaults[key]])) as Pick<Saved, K>;
}

export async function save(values: Partial<Saved>): Promise<void> {
  await chrome.storage.local.set(values);
}

export function onSaved(listener: (keys: string[]) => void): () => void {
  const handler = (changes: object, area: string) => {
    if (area === "local") listener(Object.keys(changes));
  };
  chrome.storage.onChanged.addListener(handler);
  return () => chrome.storage.onChanged.removeListener(handler);
}

export async function readCounting(): Promise<Counting | null> {
  const { counting } = await chrome.storage.session.get("counting");
  return (counting as Counting | undefined) ?? null;
}

export async function saveCounting(counting: Counting | null): Promise<void> {
  await (counting ? chrome.storage.session.set({ counting }) : chrome.storage.session.remove("counting"));
}

/** Keeps saved values, above all the key, away from code that runs inside web pages. */
export async function lockStorage(): Promise<void> {
  await chrome.storage.local.setAccessLevel({ accessLevel: "TRUSTED_CONTEXTS" });
}
