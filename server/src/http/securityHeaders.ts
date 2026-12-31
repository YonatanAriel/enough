/**
 * Cross-Origin-Opener-Policy is left out on purpose. An app may open the sign-in page in a popup and wait for its own
 * page to report back through `window.opener`. That link would be cut for good, also after the way back to the app.
 */
const DEFAULTS: Record<string, string> = {
  "Cache-Control": "no-store",
  "Content-Security-Policy": "default-src 'none'; frame-ancestors 'none'; base-uri 'none'",
  "Cross-Origin-Resource-Policy": "same-origin",
  "Permissions-Policy": "camera=(), geolocation=(), microphone=()",
  "Referrer-Policy": "no-referrer",
  "Strict-Transport-Security": "max-age=31536000",
  "X-Content-Type-Options": "nosniff",
  "X-Frame-Options": "DENY",
  "X-Robots-Tag": "noindex",
};

/** Adds the protective headers that a handler didn't set itself. */
export function withSecurityHeaders(response: Response): Response {
  const guarded = new Response(response.body, response);
  for (const [name, value] of Object.entries(DEFAULTS)) {
    if (!guarded.headers.has(name)) guarded.headers.set(name, value);
  }
  return guarded;
}
