import { toBase64Url } from "./base64Url.ts";

/** 256 random bits, safe in addresses and headers. */
export function randomToken(): string {
  return toBase64Url(crypto.getRandomValues(new Uint8Array(32)));
}
