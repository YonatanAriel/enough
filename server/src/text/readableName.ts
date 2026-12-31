/** The byte order mark counts as a space in JavaScript, but it doesn't show. */
const SPACES = /[^\S\uFEFF]+/g;
/**
 * Characters that don't show, turn text around or start a new line. Unicode calls some of them letters or marks, such
 * as the Hangul fillers and the variation selectors, and the empty Braille pattern a symbol.
 */
const HIDDEN = /[\p{C}\p{Zl}\p{Zp}\p{Default_Ignorable_Code_Point}\u2800]/gu;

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
