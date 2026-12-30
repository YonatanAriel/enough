import { sha256Hex } from "../crypto/digest.ts";
import { HttpError } from "../http/httpError.ts";
import type { Visit } from "../http/route.ts";
import { requireKey } from "../keys/deviceKeys.ts";
import { loadPhone } from "../history/phone.ts";
import { rulesForExtension } from "./rulesForExtension.ts";

/** GET /v1/rules: the rules for the browser extension, or 304 when nothing changed. */
export async function getRules({ request, env }: Visit): Promise<Response> {
  await requireKey("extension", request, env);
  const rules = (await loadPhone(env.DB))?.rules;
  if (rules === undefined) throw new HttpError(404, "no_rules", "The phone hasn't sent any rules yet.");

  const body = JSON.stringify(rulesForExtension(rules));
  const tag = `"${(await sha256Hex(body)).slice(0, 32)}"`;
  const headers = { ETag: tag, "Cache-Control": "private, no-cache", "Content-Type": "application/json" };
  const isKnown = tagsIn(request.headers.get("If-None-Match")).includes(tag);
  return isKnown ? new Response(null, { status: 304, headers }) : new Response(body, { headers });
}

/** Cloudflare may mark a tag as weak when it compresses an answer, so `W/` is ignored. */
function tagsIn(header: string | null): string[] {
  return (header ?? "").split(",").map((tag) => tag.trim().replace(/^W\//, ""));
}
