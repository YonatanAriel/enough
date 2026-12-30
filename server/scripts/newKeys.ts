import { sha256Hex } from "../src/crypto/digest.ts";
import { randomToken } from "../src/crypto/randomToken.ts";
import { normaliseOwnerKey } from "../src/oauth/ownerKey.ts";

/** Digits and capitals without I, L, O and U, which are easy to misread. */
const ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
const OWNER_KEY_LENGTH = 25;

/** The three keys, and their hashes for the server. */
export interface NewKeys {
  owner: string;
  phone: string;
  extension: string;
  hashes: Record<"OWNER_KEY_HASH" | "PHONE_KEY_HASH" | "EXTENSION_KEY_HASH", string>;
}

export async function newKeys(): Promise<NewKeys> {
  const [owner, phone, extension] = [newOwnerKey(), randomToken(), randomToken()];
  return {
    owner,
    phone,
    extension,
    hashes: {
      OWNER_KEY_HASH: await sha256Hex(normaliseOwnerKey(owner)),
      PHONE_KEY_HASH: await sha256Hex(phone),
      EXTENSION_KEY_HASH: await sha256Hex(extension),
    },
  };
}

/** 125 random bits in groups of five, because the owner types this one by hand. */
function newOwnerKey(): string {
  const bytes = crypto.getRandomValues(new Uint8Array(OWNER_KEY_LENGTH));
  const letters = Array.from(bytes, (byte) => ALPHABET[byte % ALPHABET.length]).join("");
  return letters.match(/.{5}/g)?.join("-") ?? letters;
}
