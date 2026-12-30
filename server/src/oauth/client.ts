import { readableName } from "../text/readableName.ts";

const MAX_NAME_LENGTH = 60;

/** An app that asks to be let in. Its name is only what it says about itself. */
export interface Client {
  id: string;
  name: string;
  redirectUris: string[];
}

export function clientName(name: unknown): string {
  return typeof name === "string" ? readableName(name, MAX_NAME_LENGTH) : "";
}

export function isListOfText(value: unknown): value is string[] {
  return Array.isArray(value) && value.every((item) => typeof item === "string");
}
