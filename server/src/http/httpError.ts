/** Ends a request with a status and a short code. [detail] must never repeat what was sent. */
export class HttpError extends Error {
  readonly status: number;
  readonly code: string;
  readonly detail: string | undefined;
  readonly headers: Record<string, string>;

  constructor(status: number, code: string, detail?: string, headers: Record<string, string> = {}) {
    super(code);
    this.status = status;
    this.code = code;
    this.detail = detail;
    this.headers = headers;
  }

  toResponse(): Response {
    const body = { error: this.code, ...(this.detail === undefined ? {} : { error_description: this.detail }) };
    return Response.json(body, { status: this.status, headers: this.headers });
  }
}
