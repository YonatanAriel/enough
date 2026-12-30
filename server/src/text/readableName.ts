const SPACES = /\s+/g;
/** Characters that don't show, turn text around or start a new line. */
const HIDDEN = /[\p{C}\p{Zl}\p{Zp}]/gu;

/** A name that others wrote, on one line and without anything hidden in it. */
export function readableName(name: string, maxLength: number): string {
  const shown = name.replace(SPACES, " ").replace(HIDDEN, "").trim();
  // Counts whole characters, so that no emoji is cut in half.
  return [...shown].slice(0, maxLength).join("").trimEnd();
}

/** The same name inside a sentence. The quotes show where the name ends, and nothing in it can close them. */
export function quoted(name: string): string {
  return JSON.stringify(name);
}
