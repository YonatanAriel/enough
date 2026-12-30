import type { Env } from "../env.ts";
import { HttpError } from "./httpError.ts";
import type { Method, Route } from "./route.ts";
import { isLoopback } from "./loopback.ts";

/** Finds the handler for a request and turns every failure into a short answer without details. */
export async function dispatch(request: Request, env: Env, routes: Record<string, Route>): Promise<Response> {
  const url = new URL(request.url);
  try {
    if (url.protocol !== "https:" && !isLoopback(url)) throw new HttpError(403, "https_required");
    const route = Object.hasOwn(routes, url.pathname) ? routes[url.pathname] : undefined;
    if (route === undefined) throw new HttpError(404, "not_found");
    const handler = Object.hasOwn(route, request.method) ? route[request.method as Method] : undefined;
    if (handler === undefined) {
      throw new HttpError(405, "method_not_allowed", undefined, { Allow: Object.keys(route).join(", ") });
    }
    return await handler({ request, env, url, now: Math.floor(Date.now() / 1000) });
  } catch (error) {
    if (error instanceof HttpError) return error.toResponse();
    console.error(`${request.method} ${url.pathname} failed: ${error instanceof Error ? error.name : "unknown"}`);
    return new HttpError(503, "temporarily_unavailable", undefined, { "Retry-After": "300" }).toResponse();
  }
}
