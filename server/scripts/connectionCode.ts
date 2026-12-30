import { fromBase64Url, toBase64Url } from "../src/crypto/base64Url.ts";

/** What a phone or a browser extension needs to reach the server. */
export interface Connection {
  url: string;
  key: string;
}

/** One line to paste instead of an address and a key: base64url of `{"url":…,"key":…}`. */
export function encodeConnection({ url, key }: Connection): string {
  return toBase64Url(new TextEncoder().encode(JSON.stringify({ url, key })));
}

export function decodeConnection(code: string): Connection {
  return JSON.parse(new TextDecoder().decode(fromBase64Url(code))) as Connection;
}
