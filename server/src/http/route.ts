import type { Env } from "../env.ts";

/** One request with everything a handler needs. */
export interface Visit {
  request: Request;
  env: Env;
  url: URL;
  /** Unix seconds. */
  now: number;
}

export type Handler = (visit: Visit) => Response | Promise<Response>;

export type Method = "GET" | "POST" | "DELETE";

export type Route = Partial<Record<Method, Handler>>;
