import { readForm } from "../http/body.ts";
import { HttpError } from "../http/httpError.ts";
import type { Visit } from "../http/route.ts";
import { ACCESS_SECONDS, endGrant, issueTokens, useCode, useRefreshToken } from "./grants.ts";
import { provesChallenge } from "./pkce.ts";
import { isOurResource, SCOPE } from "./scope.ts";

const MAX_BODY_BYTES = 16 * 1024;

type Form = Map<string, string>;

/** POST /oauth/token: a code or a refresh token against a new pair of tokens. */
export async function postToken(visit: Visit): Promise<Response> {
  const form = await readForm(visit.request, MAX_BODY_BYTES);
  if (!isOurResource(form.get("resource"), visit.url.origin)) throw new HttpError(400, "invalid_target");

  const grantId = await grantBehind(form, visit);
  const tokens = grantId === null ? null : await issueTokens(visit.env.DB, grantId, visit.now);
  if (tokens === null) throw new HttpError(400, "invalid_grant");
  return Response.json({
    access_token: tokens.access,
    token_type: "Bearer",
    expires_in: ACCESS_SECONDS,
    refresh_token: tokens.refresh,
    scope: SCOPE,
  });
}

function grantBehind(form: Form, visit: Visit): Promise<string | null> {
  switch (form.get("grant_type")) {
    case "authorization_code":
      return redeemCode(form, visit);
    case "refresh_token":
      return redeemRefreshToken(form, visit);
    default:
      throw new HttpError(400, "unsupported_grant_type");
  }
}

/** A code is spent by the first try, right or wrong. */
async function redeemCode(form: Form, { env, now }: Visit): Promise<string | null> {
  const used = await useCode(env.DB, required(form, "code"), now);
  if (used === null) return null;
  const redirectUri = form.get("redirect_uri") ?? used.redirectUri;
  const isSame = used.clientId === form.get("client_id") && used.redirectUri === redirectUri;
  if (isSame && (await provesChallenge(form.get("code_verifier"), used.challenge))) return used.grantId;
  await endGrant(env.DB, used.grantId);
  return null;
}

async function redeemRefreshToken(form: Form, { env, now }: Visit): Promise<string | null> {
  const used = await useRefreshToken(env.DB, required(form, "refresh_token"), now);
  if (used === null) return null;
  if (used.clientId === form.get("client_id")) return used.grantId;
  await endGrant(env.DB, used.grantId);
  return null;
}

function required(form: Form, name: string): string {
  const value = form.get(name);
  if (value === undefined || value === "") throw new HttpError(400, "invalid_request", `${name} is missing.`);
  return value;
}
