import { randomToken } from "../crypto/randomToken.ts";
import { sha256Hex } from "../crypto/digest.ts";

const CODE_SECONDS = 60;
export const ACCESS_SECONDS = 60 * 60;
/** Counts from the last use, so an assistant that is used at least every three months stays signed in for a year. */
const REFRESH_SECONDS = 90 * 24 * 60 * 60;
/** Counts from the moment the owner typed the key. After that the key is asked for again. */
const GRANT_SECONDS = 365 * 24 * 60 * 60;

export interface CodeRequest {
  clientId: string;
  redirectUri: string;
  challenge: string;
  resource: string;
}

export interface UsedCode extends CodeRequest {
  grantId: string;
}

export interface UsedRefreshToken {
  grantId: string;
  clientId: string;
}

export interface TokenPair {
  access: string;
  refresh: string;
}

export async function createCode(db: D1Database, request: CodeRequest, now: number): Promise<string> {
  const [code, grantId] = [randomToken(), crypto.randomUUID()];
  await db.batch([
    db
      .prepare("INSERT INTO grants (id, client_id, resource, created_at) VALUES (?, ?, ?, ?)")
      .bind(grantId, request.clientId, request.resource, now),
    db
      .prepare("INSERT INTO codes (hash, grant_id, redirect_uri, challenge, expires_at) VALUES (?, ?, ?, ?, ?)")
      .bind(await sha256Hex(code), grantId, request.redirectUri, request.challenge, now + CODE_SECONDS),
  ]);
  return code;
}

/** Uses a code up. Null when it is unknown, too old or already used. */
export async function useCode(db: D1Database, code: string, now: number): Promise<UsedCode | null> {
  const hash = await sha256Hex(code);
  if (!(await useOnce(db, "codes", hash, now))) return null;
  return db
    .prepare(
      `
      SELECT grant_id AS grantId, client_id AS clientId, redirect_uri AS redirectUri, challenge, resource
      FROM codes JOIN grants ON grants.id = grant_id WHERE hash = ?`,
    )
    .bind(hash)
    .first<UsedCode>();
}

/** Uses a refresh token up. Null when it is unknown, too old or already used. */
export async function useRefreshToken(db: D1Database, token: string, now: number): Promise<UsedRefreshToken | null> {
  const hash = await sha256Hex(token);
  if (!(await useOnce(db, "tokens", hash, now, "AND kind = 'refresh'"))) return null;
  return db
    .prepare(
      `SELECT grant_id AS grantId, client_id AS clientId
      FROM tokens JOIN grants ON grants.id = grant_id WHERE hash = ?`,
    )
    .bind(hash)
    .first<UsedRefreshToken>();
}

/** Null when the grant was ended in the meantime or is a year old. No token outlives its grant. */
export async function issueTokens(db: D1Database, grantId: string, now: number): Promise<TokenPair | null> {
  const [access, refresh] = [randomToken(), randomToken()];
  const insert = db.prepare(`
    INSERT INTO tokens (hash, grant_id, kind, expires_at)
    SELECT ?1, id, ?2, min(?3, created_at + ?4) FROM grants WHERE id = ?5 AND created_at + ?4 > ?6`);
  const save = async (token: string, kind: string, seconds: number) =>
    insert.bind(await sha256Hex(token), kind, now + seconds, GRANT_SECONDS, grantId, now);
  const [saved] = await db.batch([
    await save(access, "access", ACCESS_SECONDS),
    await save(refresh, "refresh", REFRESH_SECONDS),
  ]);
  return saved?.meta.changes === 1 ? { access, refresh } : null;
}

export async function endGrant(db: D1Database, grantId: string): Promise<void> {
  await db.prepare("DELETE FROM grants WHERE id = ?").bind(grantId).run();
}

/**
 * Marks a row as used in one step, so two requests at the same moment can't both succeed.
 * A second use means that someone has a copy. Nobody can tell who is the thief, so everything from it is ended.
 */
async function useOnce(
  db: D1Database,
  table: "codes" | "tokens",
  hash: string,
  now: number,
  only = "",
): Promise<boolean> {
  const marked = await db
    .prepare(`UPDATE ${table} SET used_at = ?1 WHERE hash = ?2 AND used_at IS NULL AND expires_at > ?1 ${only}`)
    .bind(now, hash)
    .run();
  if (marked.meta.changes === 1) return true;
  await db
    .prepare(`DELETE FROM grants WHERE id IN (SELECT grant_id FROM ${table} WHERE hash = ? AND used_at IS NOT NULL)`)
    .bind(hash)
    .run();
  return false;
}
