export type Id = string | number;

/** A request, or a notification when there is no id. */
export interface Message {
  id: Id | undefined;
  method: string;
  params: Record<string, unknown>;
}

export const INVALID_REQUEST = -32600;
export const METHOD_NOT_FOUND = -32601;
export const INVALID_PARAMS = -32602;

/** Null when [body] isn't one JSON-RPC 2.0 request or notification. Lists of messages are not part of the protocol. */
export function parseMessage(body: unknown): Message | null {
  if (!isRecord(body) || body["jsonrpc"] !== "2.0" || typeof body["method"] !== "string") return null;
  const { id, method, params = {} } = body;
  if (id !== undefined && typeof id !== "string" && typeof id !== "number") return null;
  return isRecord(params) ? { id, method, params } : null;
}

export function success(id: Id, result: Record<string, unknown>): Response {
  return Response.json({ jsonrpc: "2.0", id, result });
}

export function failure(status: number, id: Id | undefined, code: number, message: string, data?: object): Response {
  const error = { code, message, ...(data === undefined ? {} : { data }) };
  return Response.json({ jsonrpc: "2.0", ...(id === undefined ? {} : { id }), error }, { status });
}

export function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
