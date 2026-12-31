import type { Visit } from "../http/route.ts";
import { callTool } from "./callTool.ts";
import { failure, INVALID_PARAMS, isRecord, METHOD_NOT_FOUND, success, type Message } from "./jsonRpc.ts";
import { CAPABILITIES, INSTRUCTIONS, LEGACY_VERSIONS, MODERN_VERSIONS, SERVER_INFO } from "./server.ts";
import { TOOL_LIST, TOOLS } from "./tools.ts";

const HEADER_MISMATCH = -32020;
const UNSUPPORTED_VERSION = -32022;

const VERSION_KEY = "io.modelcontextprotocol/protocolVersion";
const CAPABILITIES_KEY = "io.modelcontextprotocol/clientCapabilities";
const SERVER_INFO_KEY = "io.modelcontextprotocol/serverInfo";

const CACHE_HINT = { ttlMs: 60 * 60 * 1000, cacheScope: "public" };

/** A client of version 2026-07-28 or later says which version it speaks in every request, body and header alike. */
export function isModern({ params, method }: Message, versionHeader: string | null): boolean {
  const isNamed = versionHeader !== null && MODERN_VERSIONS.includes(versionHeader);
  return isNamed || method === "server/discover" || versionIn(params) !== undefined;
}

export async function answerModern(message: Message, { request, env, now }: Visit): Promise<Response> {
  const { id, method, params } = message;
  const refusal = refusalOf(message, request.headers);
  if (refusal !== null) return refusal;
  if (id === undefined) return new Response(null, { status: 202 });

  switch (method) {
    case "server/discover": {
      const supportedVersions = [...MODERN_VERSIONS, ...LEGACY_VERSIONS];
      const about = { supportedVersions, capabilities: CAPABILITIES, instructions: INSTRUCTIONS };
      return success(id, complete({ ...about, ...CACHE_HINT }));
    }
    case "tools/list":
      return success(id, complete({ tools: TOOL_LIST, ...CACHE_HINT }));
    case "tools/call": {
      const tool = TOOLS.find(({ name }) => name === params["name"]);
      if (tool === undefined) return failure(400, id, INVALID_PARAMS, "Unknown tool");
      return success(id, complete(await callTool(tool, params["arguments"], env.DB, now)));
    }
    default:
      return failure(404, id, METHOD_NOT_FOUND, "Method not found");
  }
}

/** The headers repeat parts of the body. If they differ, something on the way was told a different story. */
function refusalOf({ id, method, params }: Message, headers: Headers): Response | null {
  const version = versionIn(params);
  const meta = params["_meta"];
  if (typeof version !== "string" || !isRecord(meta) || !isRecord(meta[CAPABILITIES_KEY])) {
    return failure(400, id, INVALID_PARAMS, `_meta needs ${VERSION_KEY} and ${CAPABILITIES_KEY}`);
  }
  const mismatch = (name: string) => failure(400, id, HEADER_MISMATCH, `Header mismatch: ${name}`);
  if (headers.get("MCP-Protocol-Version") !== version) return mismatch("MCP-Protocol-Version");
  if (!MODERN_VERSIONS.includes(version)) return unsupportedVersion(id);
  if (headers.get("Mcp-Method") !== method) return mismatch("Mcp-Method");
  if (method === "tools/call" && decoded(headers.get("Mcp-Name")) !== params["name"]) return mismatch("Mcp-Name");
  return null;
}

/** The protocol wants a `requested`. It doesn't hold the version, because errors never repeat what was sent. */
export function unsupportedVersion(id: Message["id"]): Response {
  const data = { supported: [...MODERN_VERSIONS, ...LEGACY_VERSIONS], requested: "unknown" };
  return failure(400, id, UNSUPPORTED_VERSION, "Unsupported protocol version", data);
}

function versionIn(params: Message["params"]): unknown {
  const meta = params["_meta"];
  return isRecord(meta) ? meta[VERSION_KEY] : undefined;
}

function complete(result: Record<string, unknown>): Record<string, unknown> {
  return { resultType: "complete", ...result, _meta: { [SERVER_INFO_KEY]: SERVER_INFO } };
}

/** Names outside plain ASCII travel as `=?base64?…?=`. */
function decoded(header: string | null): string | null {
  const encoded = /^=\?base64\?([A-Za-z0-9+/]*={0,2})\?=$/.exec(header ?? "")?.[1];
  if (encoded === undefined) return header;
  try {
    return new TextDecoder().decode(Uint8Array.from(atob(encoded), (char) => char.charCodeAt(0)));
  } catch {
    return null;
  }
}
