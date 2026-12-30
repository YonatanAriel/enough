import { readJson } from "../http/body.ts";
import { HttpError } from "../http/httpError.ts";
import type { Visit } from "../http/route.ts";
import { requireAccessToken } from "../oauth/accessToken.ts";
import { failure, INVALID_REQUEST, parseMessage } from "./jsonRpc.ts";
import { answerLegacy } from "./legacyProtocol.ts";
import { answerModern, isModern, unsupportedVersion } from "./modernProtocol.ts";
import { LEGACY_VERSIONS } from "./server.ts";

const MAX_BODY_BYTES = 64 * 1024;

/** POST /mcp: Streamable HTTP without streams. Every request gets one JSON answer and leaves nothing behind. */
export async function postMcp(visit: Visit): Promise<Response> {
  const { request } = visit;
  refuseForeignPages(visit);
  await requireAccessToken(visit);

  const message = parseMessage(await readJson(request, MAX_BODY_BYTES));
  if (message === null) return failure(400, undefined, INVALID_REQUEST, "Invalid request");
  const version = request.headers.get("MCP-Protocol-Version");
  if (isModern(message, version)) return answerModern(message, visit);

  const isKnown = version === null || message.method === "initialize" || LEGACY_VERSIONS.includes(version);
  return isKnown ? answerLegacy(message, visit) : unsupportedVersion(message.id, version);
}

/** There is no stream to open and nothing to close. Signing in still comes first. */
export async function refuseMcpStream(visit: Visit): Promise<Response> {
  refuseForeignPages(visit);
  await requireAccessToken(visit);
  throw new HttpError(405, "method_not_allowed", undefined, { Allow: "POST" });
}

/** Browsers name the page behind a request. Only pages that may receive a sign-in may talk to this address. */
function refuseForeignPages({ request, env, url }: Visit): void {
  const origin = request.headers.get("Origin");
  if (origin === null) return;
  const known = [url.origin, ...env.ALLOWED_REDIRECT_URIS.map((uri) => new URL(uri).origin)];
  if (!known.includes(origin)) throw new HttpError(403, "forbidden_origin");
}
