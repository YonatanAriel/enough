import { readJson } from "../http/body.ts";
import { HttpError } from "../http/httpError.ts";
import type { Visit } from "../http/route.ts";
import { clientName, isListOfText } from "./client.ts";
import { makeClientId } from "./clientId.ts";
import { isAcceptable } from "./redirects.ts";

const MAX_BODY_BYTES = 16 * 1024;
const MAX_REDIRECT_URIS = 5;

/**
 * POST /oauth/register (RFC 7591). The newer way, a metadata document on the app's own site, is not offered: this
 * server would have to fetch it, and such sites often turn away requests that come from a Worker.
 */
export async function postRegister({ request, env, now }: Visit): Promise<Response> {
  const body = await readJson(request, MAX_BODY_BYTES);
  if (typeof body !== "object" || body === null) throw new HttpError(400, "invalid_client_metadata");

  const { redirect_uris: redirectUris, client_name } = body as Record<string, unknown>;
  if (!isListOfText(redirectUris) || redirectUris.length === 0 || redirectUris.length > MAX_REDIRECT_URIS) {
    throw new HttpError(400, "invalid_redirect_uri", `Send 1 to ${MAX_REDIRECT_URIS} redirect_uris.`);
  }
  if (!redirectUris.every((uri) => isAcceptable(uri, env))) {
    throw new HttpError(400, "invalid_redirect_uri", "This server doesn't send sign-ins there.");
  }

  const name = clientName(client_name);
  const registration = {
    client_id: makeClientId({ name, redirectUris }),
    client_id_issued_at: now,
    client_name: name,
    redirect_uris: redirectUris,
    grant_types: ["authorization_code", "refresh_token"],
    response_types: ["code"],
    token_endpoint_auth_method: "none",
  };
  return Response.json(registration, { status: 201 });
}
