const BEARER = /^Bearer +([A-Za-z0-9._~+/-]{16,512}=*)$/i;

/** The key or token in the Authorization header, or null. */
export function bearerToken(request: Request): string | null {
  return BEARER.exec(request.headers.get("Authorization") ?? "")?.[1] ?? null;
}
