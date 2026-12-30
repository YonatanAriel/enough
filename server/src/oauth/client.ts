/** An app that asks to be let in. Its name is only what it says about itself. */
export interface Client {
  id: string;
  name: string;
  redirectUris: string[];
}

/** Keeps a name on one line and free of marks that could turn the text around it. */
export function cleanName(name: unknown): string {
  return typeof name === "string"
    ? name
        .replace(/[\p{C}\p{Zl}\p{Zp}]/gu, "")
        .trim()
        .slice(0, 60)
    : "";
}

export function isListOfText(value: unknown): value is string[] {
  return Array.isArray(value) && value.every((item) => typeof item === "string");
}
