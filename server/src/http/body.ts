import { HttpError } from "./httpError.ts";

/** Reads a JSON body of at most [maxBytes]. */
export async function readJson(request: Request, maxBytes: number): Promise<unknown> {
  requireType(request, "application/json");
  const text = await readText(request, maxBytes);
  try {
    return JSON.parse(text);
  } catch {
    throw new HttpError(400, "invalid_json");
  }
}

/** Reads a form body. A field that appears twice is refused, as OAuth asks. */
export async function readForm(request: Request, maxBytes: number): Promise<Map<string, string>> {
  requireType(request, "application/x-www-form-urlencoded");
  return singleValues(new URLSearchParams(await readText(request, maxBytes)));
}

export function singleValues(params: URLSearchParams): Map<string, string> {
  const values = new Map<string, string>();
  for (const [name, value] of params) {
    if (values.has(name)) throw new HttpError(400, "invalid_request", "A parameter was sent twice.");
    values.set(name, value);
  }
  return values;
}

function requireType(request: Request, type: string): void {
  const sent = request.headers.get("Content-Type")?.split(";")[0]?.trim().toLowerCase();
  if (sent !== type) throw new HttpError(415, "unsupported_media_type", `Send ${type}.`);
}

/** Stops reading at the limit, because Content-Length may be missing or wrong. */
async function readText(request: Request, maxBytes: number): Promise<string> {
  const tooLarge = new HttpError(413, "body_too_large", `At most ${maxBytes} bytes.`);
  if (Number(request.headers.get("Content-Length") ?? 0) > maxBytes) throw tooLarge;
  if (request.body === null) return "";

  const decoder = new TextDecoder("utf-8", { fatal: true });
  let size = 0;
  let text = "";
  try {
    for await (const chunk of request.body) {
      size += chunk.byteLength;
      if (size > maxBytes) throw tooLarge;
      text += decoder.decode(chunk, { stream: true });
    }
    return text + decoder.decode();
  } catch (error) {
    throw error instanceof HttpError ? error : new HttpError(400, "invalid_encoding", "Send UTF-8.");
  }
}
