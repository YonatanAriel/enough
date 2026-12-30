import { toBase64Url } from "../../src/crypto/base64Url.ts";
import { sha256 } from "../../src/crypto/digest.ts";
import { randomToken } from "../../src/crypto/randomToken.ts";
import { ORIGIN, type TestServer } from "./testServer.ts";

export const CALLBACK = "http://localhost:3118/callback";
export const RESOURCE = `${ORIGIN}/mcp`;

export interface Tokens {
  access_token: string;
  refresh_token: string;
  expires_in: number;
}

/** Plays the part of an assistant that signs in the way real ones do. */
export class Assistant {
  readonly verifier = randomToken();
  readonly state = randomToken();
  clientId = "";
  private readonly server: TestServer;

  constructor(server: TestServer) {
    this.server = server;
  }

  async register(redirectUri = CALLBACK): Promise<Response> {
    const body = JSON.stringify({ client_name: "Test assistant", redirect_uris: [redirectUri] });
    const headers = { "Content-Type": "application/json" };
    const response = await this.server.send("/oauth/register", { method: "POST", headers, body });
    if (response.ok) this.clientId = ((await response.clone().json()) as { client_id: string }).client_id;
    return response;
  }

  async request(changes: Record<string, string | null> = {}): Promise<URLSearchParams> {
    const wanted: Record<string, string | null> = {
      client_id: this.clientId,
      redirect_uri: CALLBACK,
      response_type: "code",
      code_challenge: toBase64Url(await sha256(this.verifier)),
      code_challenge_method: "S256",
      resource: RESOURCE,
      state: this.state,
      ...changes,
    };
    return new URLSearchParams(Object.entries(wanted).filter((entry): entry is [string, string] => entry[1] !== null));
  }

  async openPage(changes: Record<string, string | null> = {}, headers: Record<string, string> = {}): Promise<Response> {
    return this.server.send(`/oauth/authorize?${await this.request(changes)}`, { headers });
  }

  /** Sends the form as a browser would after the owner typed [ownerKey]. */
  async allow(
    ownerKey: string,
    headers: Record<string, string> = {},
    changes: Record<string, string | null> = {},
  ): Promise<Response> {
    const body = await this.request(changes);
    body.set("owner_key", ownerKey);
    return this.server.send("/oauth/authorize", { method: "POST", headers: { Origin: ORIGIN, ...headers }, body });
  }

  async codeFrom(page: Response): Promise<string> {
    const address = /href="([^"]+)"/.exec(await page.text())?.[1]?.replaceAll("&amp;", "&") ?? "";
    return new URL(address).searchParams.get("code") ?? "";
  }

  exchange(code: string, changes: Record<string, string> = {}): Promise<Response> {
    return this.token({
      grant_type: "authorization_code",
      code,
      redirect_uri: CALLBACK,
      code_verifier: this.verifier,
      ...changes,
    });
  }

  refresh(refreshToken: string, changes: Record<string, string> = {}): Promise<Response> {
    return this.token({ grant_type: "refresh_token", refresh_token: refreshToken, ...changes });
  }

  async signIn(): Promise<Tokens> {
    await this.register();
    const code = await this.codeFrom(await this.allow(this.server.keys.owner));
    return (await (await this.exchange(code)).json()) as Tokens;
  }

  private token(fields: Record<string, string>): Promise<Response> {
    const body = new URLSearchParams({ client_id: this.clientId, resource: RESOURCE, ...fields });
    return this.server.send("/oauth/token", { method: "POST", body });
  }
}

export function ping(server: TestServer, accessToken: string | null, origin = ORIGIN): Promise<Response> {
  const headers = {
    "Content-Type": "application/json",
    ...(accessToken === null ? {} : { Authorization: `Bearer ${accessToken}` }),
  };
  const body = JSON.stringify({ jsonrpc: "2.0", id: 1, method: "ping" });
  return server.send("/mcp", { method: "POST", headers, body }, origin);
}
