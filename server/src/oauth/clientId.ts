import { fromBase64Url, toBase64Url } from "../crypto/base64Url.ts";
import { clientName, isListOfText, type Client } from "./client.ts";

const PREFIX = "app.";
const MAX_LENGTH = 3000;

/**
 * Registering is open to anyone, so a registration proves nothing and needs no storage: the id is the registration.
 * Nobody can fill the database this way. What an id claims is checked on every use, so making one up gains nothing.
 */
export function makeClientId({ name, redirectUris }: Omit<Client, "id">): string {
  return PREFIX + toBase64Url(new TextEncoder().encode(JSON.stringify([name, ...redirectUris])));
}

export function readClientId(id: string): Client | null {
  if (!id.startsWith(PREFIX) || id.length > MAX_LENGTH) return null;
  try {
    const parts: unknown = JSON.parse(new TextDecoder().decode(fromBase64Url(id.slice(PREFIX.length))));
    if (!isListOfText(parts)) return null;
    const [name = "", ...redirectUris] = parts;
    return makeClientId({ name, redirectUris }) === id ? { id, name: clientName(name), redirectUris } : null;
  } catch {
    return null;
  }
}
