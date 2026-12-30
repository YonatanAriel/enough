import type { Visit } from "../http/route.ts";
import { callTool } from "./callTool.ts";
import { failure, INVALID_PARAMS, METHOD_NOT_FOUND, success, type Id, type Message } from "./jsonRpc.ts";
import { CAPABILITIES, INSTRUCTIONS, LEGACY_VERSIONS, SERVER_INFO } from "./server.ts";
import { TOOL_LIST, TOOLS } from "./tools.ts";

/** Protocol versions up to 2025-11-25. No state is kept, so no session id is handed out. */
export async function answerLegacy({ id, method, params }: Message, { env, now }: Visit): Promise<Response> {
  if (id === undefined) return new Response(null, { status: 202 });
  switch (method) {
    case "initialize":
      return success(id, initialize(params["protocolVersion"]));
    case "ping":
      return success(id, {});
    case "tools/list":
      return success(id, { tools: TOOL_LIST });
    case "tools/call":
      return callByName(id, params, env.DB, now);
    default:
      return failure(200, id, METHOD_NOT_FOUND, "Method not found");
  }
}

/** Agrees to a version we both know, and otherwise offers the newest one. */
function initialize(wanted: unknown) {
  const protocolVersion = LEGACY_VERSIONS.find((version) => version === wanted) ?? LEGACY_VERSIONS[0];
  return { protocolVersion, capabilities: CAPABILITIES, serverInfo: SERVER_INFO, instructions: INSTRUCTIONS };
}

async function callByName(id: Id, params: Message["params"], db: D1Database, now: number): Promise<Response> {
  const tool = TOOLS.find(({ name }) => name === params["name"]);
  if (tool === undefined) return failure(200, id, INVALID_PARAMS, "Unknown tool");
  return success(id, await callTool(tool, params["arguments"], db, now));
}
