import type { Env } from "../env.ts";
import { sameText, sha256Hex } from "../crypto/digest.ts";
import { bearerToken } from "./bearerToken.ts";
import { HttpError } from "../http/httpError.ts";

type Device = "phone" | "extension";

/** Lets a request through only with the key of [device]. The other device's key is known, but not allowed. */
export async function requireKey(device: Device, request: Request, env: Env): Promise<void> {
  const owner = await ownerOfKey(bearerToken(request), env);
  if (owner === null) throw new HttpError(401, "invalid_key", undefined, { "WWW-Authenticate": "Bearer" });
  if (owner !== device) throw new HttpError(403, "forbidden", "This key can't be used for that.");
}

async function ownerOfKey(key: string | null, env: Env): Promise<Device | null> {
  if (key === null) return null;
  const hash = await sha256Hex(key);
  const isPhone = matches(hash, env.PHONE_KEY_HASH);
  const isExtension = matches(hash, env.EXTENSION_KEY_HASH);
  if (isPhone) return "phone";
  return isExtension ? "extension" : null;
}

function matches(hash: string, expected: string | undefined): boolean {
  return expected !== undefined && sameText(hash, expected.trim().toLowerCase());
}
