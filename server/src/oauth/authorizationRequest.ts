import type { Visit } from "../http/route.ts";
import type { Client } from "./client.ts";
import { readClientId } from "./clientId.ts";
import { isChallenge } from "./pkce.ts";
import { isAcceptable, isRegistered } from "./redirects.ts";
import { isOurResource } from "./scope.ts";

const MAX_STATE_LENGTH = 2048;

/** A checked request of an app to be let in. */
export interface AuthorizationRequest {
  client: Client;
  redirectUri: string;
  state: string | undefined;
  challenge: string;
}

/** The app or its address isn't known, so nothing may be sent there. The owner gets a page instead. */
export class UnknownApp extends Error {}

/** The app is known but asked for something wrong, and is told so at its own address. */
export class RefusedRequest extends Error {
  readonly location: string;

  constructor(location: string) {
    super("refused");
    this.location = location;
  }
}

export function readAuthorizationRequest(params: Map<string, string>, { env, url }: Visit): AuthorizationRequest {
  const redirectUri = params.get("redirect_uri") ?? "";
  if (!isAcceptable(redirectUri, env)) throw new UnknownApp();
  const client = readClientId(params.get("client_id") ?? "");
  if (client === null || !isRegistered(redirectUri, client.redirectUris)) throw new UnknownApp();

  const state = params.get("state");
  if (state !== undefined && state.length > MAX_STATE_LENGTH) throw new UnknownApp();
  const refuse = (error: string) => new RefusedRequest(answerAddress(redirectUri, url.origin, state, { error }));
  if (params.get("response_type") !== "code") throw refuse("unsupported_response_type");
  const challenge = params.get("code_challenge");
  if (params.get("code_challenge_method") !== "S256" || !isChallenge(challenge)) throw refuse("invalid_request");
  if (!isOurResource(params.get("resource"), url.origin)) throw refuse("invalid_target");
  return { client, redirectUri, state, challenge };
}

/** Where the browser goes with the outcome. `iss` lets the app see that the answer is really from here (RFC 9207). */
export function answerAddress(
  redirectUri: string,
  issuer: string,
  state: string | undefined,
  outcome: Record<string, string>,
): string {
  const address = new URL(redirectUri);
  const answer = { ...outcome, ...(state === undefined ? {} : { state }), iss: issuer };
  for (const [name, value] of Object.entries(answer)) address.searchParams.set(name, value);
  return address.href;
}
