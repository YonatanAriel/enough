/** What Cloudflare hands to the Worker: the database, public settings and the hashes of the three keys. */
export interface Env {
  DB: D1Database;
  ALLOWED_REDIRECT_URIS: string[];
  /** SHA-256 in hex. The keys themselves never reach the server's settings. Missing means that nobody gets in. */
  PHONE_KEY_HASH?: string;
  EXTENSION_KEY_HASH?: string;
  OWNER_KEY_HASH?: string;
}
