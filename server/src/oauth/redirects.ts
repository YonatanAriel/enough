import type { Env } from "../env.ts";
import { isLoopback } from "../http/loopback.ts";

/** Whether a finished sign-in may ever be sent to [uri]: an address on the list, or a program on this computer. */
export function isAcceptable(uri: string, env: Env): boolean {
  if (env.ALLOWED_REDIRECT_URIS.includes(uri)) return URL.canParse(uri) && new URL(uri).protocol === "https:";
  if (uri.length > 300 || !URL.canParse(uri)) return false;
  const url = new URL(uri);
  return isLoopback(url) && url.username === "" && url.password === "" && !uri.includes("#");
}

/** Exact match. Only the port of a loopback address may differ, because programs get a free one (RFC 8252, 7.3). */
export function isRegistered(uri: string, registered: string[]): boolean {
  return registered.some((known) => known === uri || withoutLoopbackPort(known) === withoutLoopbackPort(uri));
}

function withoutLoopbackPort(uri: string): string {
  if (!URL.canParse(uri)) return uri;
  const url = new URL(uri);
  if (!isLoopback(url)) return uri;
  url.port = "";
  return url.href;
}
