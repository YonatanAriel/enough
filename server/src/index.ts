import type { Env } from "./env.ts";
import { cleanUp } from "./history/retention.ts";
import { dispatch } from "./http/dispatch.ts";
import type { Route } from "./http/route.ts";
import { withSecurityHeaders } from "./http/securityHeaders.ts";
import { postMcp, refuseMcpStream } from "./mcp/mcpRoute.ts";
import { getAuthorize, postAuthorize } from "./oauth/authorizeRoutes.ts";
import { authorizationServerMetadata, protectedResourceMetadata } from "./oauth/metadata.ts";
import { postRegister } from "./oauth/registerRoute.ts";
import { postToken } from "./oauth/tokenRoute.ts";
import { getRules } from "./rules/rulesRoute.ts";
import { deleteConnections, deleteData, postSync } from "./sync/syncRoutes.ts";

const ROUTES: Record<string, Route> = {
  "/v1/sync": { POST: postSync },
  "/v1/rules": { GET: getRules },
  "/v1/data": { DELETE: deleteData },
  "/v1/connections": { DELETE: deleteConnections },
  "/mcp": { POST: postMcp, GET: refuseMcpStream, DELETE: refuseMcpStream },
  "/.well-known/oauth-protected-resource": { GET: protectedResourceMetadata },
  "/.well-known/oauth-protected-resource/mcp": { GET: protectedResourceMetadata },
  "/.well-known/oauth-authorization-server": { GET: authorizationServerMetadata },
  "/oauth/register": { POST: postRegister },
  "/oauth/authorize": { GET: getAuthorize, POST: postAuthorize },
  "/oauth/token": { POST: postToken },
};

export default {
  async fetch(request, env) {
    return withSecurityHeaders(await dispatch(request, env, ROUTES));
  },

  async scheduled({ scheduledTime }, env) {
    await cleanUp(env.DB, Math.floor(scheduledTime / 1000));
  },
} satisfies ExportedHandler<Env>;
