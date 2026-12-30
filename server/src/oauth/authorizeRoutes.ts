import type { Env } from "../env.ts";
import { readForm, singleValues } from "../http/body.ts";
import { HttpError } from "../http/httpError.ts";
import type { Visit } from "../http/route.ts";
import { forgetTries, mayTry } from "./attempts.ts";
import { answerAddress, readAuthorizationRequest, RefusedRequest, UnknownApp } from "./authorizationRequest.ts";
import { createCode } from "./grants.ts";
import { isOwnerKey } from "./ownerKey.ts";
import { donePage, problemPage, signInPage, type SignInProblem } from "./pages/pages.ts";
import { languageOf } from "./pages/words.ts";
import { resourceOf } from "./scope.ts";

const MAX_BODY_BYTES = 16 * 1024;

type Form = Map<string, string>;

/** GET /oauth/authorize: asks the owner whether an app may read. */
export function getAuthorize(visit: Visit): Promise<Response> {
  return withPages(visit, async () => showSignIn(singleValues(visit.url.searchParams), visit, 200));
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
    const problem = await problemWithKey(form.get("owner_key") ?? "", request, env, now);
    if (problem !== null) return showSignIn(form, visit, problem === "tooManyTries" ? 429 : 403, problem);

    const { client, redirectUri, state, challenge } = readAuthorizationRequest(form, visit);
    const resource = resourceOf(url.origin);
    const code = await createCode(env.DB, { clientId: client.id, redirectUri, challenge, resource }, now);
    return donePage(languageOf(request, form), answerAddress(redirectUri, url.origin, state, { code }));
  });
}

async function problemWithKey(typed: string, request: Request, env: Env, now: number): Promise<SignInProblem | null> {
  if (!(await mayTry(env.DB, request, now))) return "tooManyTries";
  if (!(await isOwnerKey(typed, env.OWNER_KEY_HASH))) return "wrongKey";
  await forgetTries(env.DB, request);
  return null;
}

function showSignIn(params: Form, visit: Visit, status: number, problem?: SignInProblem): Response {
  const { client, redirectUri, state } = readAuthorizationRequest(params, visit);
  const cancelAddress = answerAddress(redirectUri, visit.url.origin, state, { error: "access_denied" });
  return signInPage({
    language: languageOf(visit.request, params),
    params,
    client,
    redirectUri,
    cancelAddress,
    problem,
    status,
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
