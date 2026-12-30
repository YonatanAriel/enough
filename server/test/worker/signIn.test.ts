import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";
import { Assistant, CALLBACK, ping, RESOURCE } from "./assistant.ts";
import { ORIGIN, startServer, type TestServer } from "./testServer.ts";

let server: TestServer;
let assistant: Assistant;
beforeAll(async () => void (server = await startServer()));
afterAll(() => server.stop());
beforeEach(async () => {
  await server.empty();
  assistant = new Assistant(server);
  await assistant.register();
});

const tries = async () => (await server.db.prepare("SELECT * FROM attempts ORDER BY who").all()).results;
const getJson = async (path: string) => (await server.send(path)).json() as Promise<Record<string, unknown>>;

describe("finding the way in", () => {
  it("starts with a 401 that points to the metadata", async () => {
    const response = await ping(server, null);
    expect(response.status).toBe(401);
    const place = `${ORIGIN}/.well-known/oauth-protected-resource/mcp`;
    expect(response.headers.get("WWW-Authenticate")).toBe(`Bearer resource_metadata="${place}", scope="usage:read"`);
    const resource = await getJson("/.well-known/oauth-protected-resource/mcp");
    expect(resource).toMatchObject({ resource: RESOURCE, authorization_servers: [ORIGIN] });
    expect(await getJson("/.well-known/oauth-protected-resource")).toEqual(resource);
    expect(await getJson("/.well-known/oauth-authorization-server")).toMatchObject({
      issuer: ORIGIN,
      registration_endpoint: `${ORIGIN}/oauth/register`,
      code_challenge_methods_supported: ["S256"],
      token_endpoint_auth_methods_supported: ["none"],
    });
  });

  it("registers only apps whose address is allowed", async () => {
    expect((await assistant.register("https://claude.ai/api/mcp/auth_callback")).status).toBe(201);
    const refused = await assistant.register("https://evil.example/callback");
    expect(refused.status).toBe(400);
    expect(await refused.json()).toMatchObject({ error: "invalid_redirect_uri" });
  });
});

describe("the page", () => {
  it("shows where the connection goes and warns about programs on this computer", async () => {
    const page = await assistant.openPage();
    expect(page.status).toBe(200);
    const text = await page.text();
    expect(text).toContain('<bdi class="host" dir="ltr">localhost:3118</bdi>');
    expect(text).toContain("This is a program on this computer");
    expect(text).toContain("Never continue from a link someone sent you");
    expect(text).toContain("“<bdi>Test assistant</bdi>”");
    expect(page.headers.get("Content-Security-Policy")).toMatch(
      /default-src 'none'.*form-action 'self'.*frame-ancestors 'none'/,
    );
  });

  it("speaks Hebrew, by the browser's language or by choice", async () => {
    const byBrowser = await assistant.openPage({}, { "Accept-Language": "he-IL,he;q=0.9,en;q=0.8" });
    const hebrew = await byBrowser.text();
    expect(hebrew).toContain('<html lang="he" dir="rtl">');
    expect(hebrew).toContain("אין להמשיך מקישור שמישהו שלח");
    const byChoice = await assistant.openPage({ ui_locales: "en" }, { "Accept-Language": "he" });
    expect(await byChoice.text()).toContain('<html lang="en" dir="ltr">');
  });

  it("escapes everything it was sent", async () => {
    const text = await (await assistant.openPage({ state: `"><script>alert(1)</script>` })).text();
    expect(text).not.toContain("<script");
    expect(text).toContain("&quot;&gt;&lt;script&gt;");
  });

  it("sends nobody to an address that isn't allowed or registered", async () => {
    for (const redirect_uri of ["https://evil.example/", "http://localhost:3118/other", null]) {
      const response = await assistant.openPage({ redirect_uri });
      expect(response.status).toBe(400);
      expect(response.headers.has("Location")).toBe(false);
    }
    expect((await assistant.openPage({ client_id: "app.made-up" })).status).toBe(400);
  });

  it("tells a known app what was wrong with its request", async () => {
    const cases: [Record<string, string | null>, string][] = [
      [{ response_type: "token" }, "unsupported_response_type"],
      [{ code_challenge: null }, "invalid_request"],
      [{ code_challenge_method: "plain" }, "invalid_request"],
      [{ resource: "https://other.example/mcp" }, "invalid_target"],
    ];
    for (const [changes, error] of cases) {
      const response = await assistant.openPage(changes);
      expect(response.status).toBe(302);
      const location = new URL(response.headers.get("Location") ?? "");
      expect(location.origin + location.pathname).toBe(CALLBACK);
      expect(Object.fromEntries(location.searchParams)).toEqual({ error, state: assistant.state, iss: ORIGIN });
    }
  });
});

describe("the owner's key", () => {
  it("gives a code, and the way back carries state and issuer", async () => {
    const page = await assistant.allow(server.keys.owner.toLowerCase().replaceAll("-", " "));
    expect(page.status).toBe(200);
    expect(page.headers.get("Referrer-Policy")).toBe("no-referrer");
    const refresh = /http-equiv="refresh" content="0;url=([^"]+)"/
      .exec(await page.text())?.[1]
      ?.replaceAll("&amp;", "&");
    const { searchParams } = new URL(refresh ?? "");
    expect(searchParams.get("state")).toBe(assistant.state);
    expect(searchParams.get("iss")).toBe(ORIGIN);
    expect(searchParams.get("code")).toMatch(/^[A-Za-z0-9_-]{43}$/);
  });

  it("must be right, and other keys don't count", async () => {
    for (const key of ["", "wrong", server.keys.phone, server.keys.extension, server.keys.hashes.OWNER_KEY_HASH]) {
      const page = await assistant.allow(key);
      expect(page.status).toBe(403);
      expect(await page.text()).toContain('role="alert"');
    }
  });

  it("still opens the door after strangers tried too often", async () => {
    for (let i = 0; i < 10; i++) expect((await assistant.allow("wrong")).status).toBe(403);
    expect((await assistant.allow("wrong")).status).toBe(429);
    expect((await assistant.allow(server.keys.owner)).status).toBe(200);
    await server.db.exec("UPDATE attempts SET window_ends_at = 1");
    expect((await assistant.allow("wrong")).status).toBe(403);
  });

  it("is counted for everyone together too, and over the limit nothing more is written", async () => {
    await assistant.allow("wrong");
    await server.db.exec("UPDATE attempts SET count = 200 WHERE who = 'everyone'");
    const before = await tries();
    expect((await assistant.allow("wrong")).status).toBe(429);
    expect(await tries()).toEqual(before);
  });

  it("is only looked at in a request from a known app", async () => {
    expect((await assistant.allow("wrong", {}, { client_id: "app.made-up" })).status).toBe(400);
    expect((await assistant.allow("wrong", {}, { response_type: "token" })).status).toBe(302);
    expect(await tries()).toEqual([]);
  });

  it("isn't accepted from another site's form", async () => {
    for (const origin of ["https://evil.example", "null"]) {
      expect((await assistant.allow(server.keys.owner, { Origin: origin })).status).toBe(403);
    }
  });
});
