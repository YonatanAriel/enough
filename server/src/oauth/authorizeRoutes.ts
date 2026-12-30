import { readForm, singleValues } from "../http/body.ts";
import { HttpError } from "../http/httpError.ts";
import type { Visit } from "../http/route.ts";
import { countWrongTry } from "./attempts.ts";
import {
  answerAddress,
  readAuthorizationRequest,
  RefusedRequest,
  UnknownApp,
  type AuthorizationRequest,
} from "./authorizationRequest.ts";
import { createCode } from "./grants.ts";
import { isOwnerKey } from "./ownerKey.ts";
import { donePage, problemPage, signInPage, type SignInProblem } from "./pages/pages.ts";
import { languageOf } from "./pages/words.ts";
import { resourceOf } from "./scope.ts";

const MAX_BODY_BYTES = 16 * 1024;

const STATUS_OF: Record<SignInProblem, number> = { wrongKey: 403, tooManyTries: 429 };

type Form = Map<string, string>;

/** GET /oauth/authorize: asks the owner whether an app may read. */
export function getAuthorize(visit: Visit): Promise<Response> {
  return withPages(visit, async () => {
    const params = singleValues(visit.url.searchParams);
    return showSignIn(readAuthorizationRequest(params, visit), params, visit);
  });
}

/**
 * POST /oauth/authorize: the owner's answer. The owner's key is asked for every time and no cookie is kept, so
 * another site has nothing to misuse. Forms sent from other sites are refused all the same.
 */
export function postAuthorize(visit: Visit): Promise<Response> {
  return withPages(visit, async () => {
    const { request, env, url, now } = visit;
    if (request.headers.get("Origin") !== url.origin) throw new HttpError(403, "forbidden_origin");
    const form = await readForm(request, MAX_BODY_BYTES);
    const wanted = readAuthorizationRequest(form, visit);
    if (!(await isOwnerKey(form.get("owner_key") ?? "", env.OWNER_KEY_HASH))) {
      const isWithinLimit = await countWrongTry(env.DB, request, now);
      return showSignIn(wanted, form, visit, isWithinLimit ? "wrongKey" : "tooManyTries");
    }

    const { client, redirectUri, state, challenge } = wanted;
    const resource = resourceOf(url.origin);
    const code = await createCode(env.DB, { clientId: client.id, redirectUri, challenge, resource }, now);
    return donePage(languageOf(request, form), answerAddress(redirectUri, url.origin, state, { code }));
  });
}

function showSignIn(
  { client, redirectUri, state }: AuthorizationRequest,
  params: Form,
  visit: Visit,
  problem?: SignInProblem,
): Response {
  const cancelAddress = answerAddress(redirectUri, visit.url.origin, state, { error: "access_denied" });
  return signInPage({
    language: languageOf(visit.request, params),
    params,
    client,
    redirectUri,
    cancelAddress,
    problem,
    status: problem === undefined ? 200 : STATUS_OF[problem],
  });
}

async function withPages(visit: Visit, answer: () => Promise<Response>): Promise<Response> {
  try {
    return await answer();
  } catch (error) {
    if (error instanceof RefusedRequest)
      return new Response(null, { status: 302, headers: { Location: error.location } });
    if (error instanceof UnknownApp) return problemPage(languageOf(visit.request, visit.url.searchParams));
    throw error;
  }
}
