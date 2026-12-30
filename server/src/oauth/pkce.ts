import { toBase64Url } from "../crypto/base64Url.ts";
import { sameText, sha256 } from "../crypto/digest.ts";

const VERIFIER = /^[A-Za-z0-9._~-]{43,128}$/;

export function isChallenge(challenge: string | undefined): challenge is string {
  return challenge !== undefined && /^[A-Za-z0-9_-]{43}$/.test(challenge);
}

/** Proves that whoever redeems a code is the one who asked for it (RFC 7636, S256). */
export async function provesChallenge(verifier: string | undefined, challenge: string): Promise<boolean> {
  if (verifier === undefined || !VERIFIER.test(verifier)) return false;
  return sameText(toBase64Url(await sha256(verifier)), challenge);
}
