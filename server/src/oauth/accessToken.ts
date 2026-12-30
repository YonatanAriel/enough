import { sha256Hex } from "../crypto/digest.ts";
import { HttpError } from "../http/httpError.ts";
import type { Visit } from "../http/route.ts";
import { bearerToken } from "../keys/bearerToken.ts";
import { resourceOf, SCOPE } from "./scope.ts";

/** Lets a request through only with an access token that is still valid and was issued for this address. */
export async function requireAccessToken({ request, env, url, now }: Visit): Promise<void> {
  const token = bearerToken(request);
  if (token !== null && (await isValid(env.DB, token, resourceOf(url.origin), now))) return;

  const isRefused = request.headers.has("Authorization");
  const challenge = [
    ...(isRefused ? ['error="invalid_token"'] : []),
    `resource_metadata="${url.origin}/.well-known/oauth-protected-resource/mcp"`,
    `scope="${SCOPE}"`,
  ];
  throw new HttpError(401, isRefused ? "invalid_token" : "unauthorized", undefined, {
    "WWW-Authenticate": `Bearer ${challenge.join(", ")}`,
  });
}

async function isValid(db: D1Database, token: string, resource: string, now: number): Promise<boolean> {
  const row = await db
    .prepare(
      `
      SELECT 1 FROM tokens JOIN grants ON grants.id = grant_id
      WHERE hash = ? AND kind = 'access' AND expires_at > ? AND resource = ?`,
    )
    .bind(await sha256Hex(token), now, resource)
    .first();
  return row !== null;
}
