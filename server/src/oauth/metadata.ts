import type { Visit } from "../http/route.ts";
import { resourceOf, SCOPE } from "./scope.ts";

/** RFC 9728: tells an assistant who may let it in. */
export function protectedResourceMetadata({ url }: Visit): Response {
  return Response.json({
    resource: resourceOf(url.origin),
    resource_name: "Enough",
    authorization_servers: [url.origin],
    scopes_supported: [SCOPE],
    bearer_methods_supported: ["header"],
  });
}

/** RFC 8414: how signing in works here. */
export function authorizationServerMetadata({ url: { origin } }: Visit): Response {
  return Response.json({
    issuer: origin,
    authorization_endpoint: `${origin}/oauth/authorize`,
    token_endpoint: `${origin}/oauth/token`,
    registration_endpoint: `${origin}/oauth/register`,
    scopes_supported: [SCOPE],
    response_types_supported: ["code"],
    response_modes_supported: ["query"],
    grant_types_supported: ["authorization_code", "refresh_token"],
    token_endpoint_auth_methods_supported: ["none"],
    code_challenge_methods_supported: ["S256"],
    authorization_response_iss_parameter_supported: true,
  });
}
