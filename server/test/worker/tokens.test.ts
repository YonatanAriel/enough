import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";
import { randomToken } from "../../src/crypto/randomToken.ts";
import { Assistant, ping, type Tokens } from "./assistant.ts";
import { asJson, startServer, type TestServer } from "./testServer.ts";

let server: TestServer;
let assistant: Assistant;
beforeAll(async () => void (server = await startServer()));
afterAll(() => server.stop());
beforeEach(async () => {
  await server.empty();
  assistant = new Assistant(server);
  await assistant.register();
});

const newCode = async () => assistant.codeFrom(await assistant.allow(server.keys.owner));
const statusWith = async (token: string) => (await ping(server, token)).status;
const expectRefusal = async (response: Response, error = "invalid_grant") => {
  expect(response.status).toBe(400);
  expect(await response.json()).toMatchObject({ error });
};

describe("a code", () => {
  it("gives tokens that open the door", async () => {
    const response = await assistant.exchange(await newCode());
    expect(response.status).toBe(200);
    expect(response.headers.get("Cache-Control")).toBe("no-store");
    const tokens = (await response.json()) as Tokens;
    expect(tokens).toMatchObject({ token_type: "Bearer", expires_in: 3600, scope: "usage:read" });
    expect(await statusWith(tokens.access_token)).toBe(200);
  });

  it("is worth nothing with a wrong verifier, and is spent by the try", async () => {
    const code = await newCode();
    await expectRefusal(await assistant.exchange(code, { code_verifier: randomToken() }));
    await expectRefusal(await assistant.exchange(code));
  });

  it("is worth nothing without a verifier, for another app or for another address", async () => {
    const changes: Record<string, string>[] = [
      { code_verifier: "" },
      { client_id: "app.other" },
      { redirect_uri: "http://localhost:9/callback" },
    ];
    for (const change of changes) await expectRefusal(await assistant.exchange(await newCode(), change));
    await expectRefusal(
      await assistant.exchange(await newCode(), { resource: "https://other.example/mcp" }),
      "invalid_target",
    );
  });

  it("works once: a second use ends what the first one gave", async () => {
    const code = await newCode();
    const tokens = (await (await assistant.exchange(code)).json()) as Tokens;
    await expectRefusal(await assistant.exchange(code));
    expect(await statusWith(tokens.access_token)).toBe(401);
    await expectRefusal(await assistant.refresh(tokens.refresh_token));
  });

  it("gives tokens to one of two requests at the same moment, at most", async () => {
    const code = await newCode();
    const answers = await Promise.all([assistant.exchange(code), assistant.exchange(code), assistant.exchange(code)]);
    expect(answers.filter(({ status }) => status === 200).length).toBeLessThanOrEqual(1);
    expect(answers.every(({ status }) => status === 200 || status === 400)).toBe(true);
  });

  it("lives for one minute", async () => {
    const code = await newCode();
    const row = await server.db
      .prepare("SELECT expires_at - created_at AS life FROM codes JOIN grants ON id = grant_id")
      .first();
    expect(row).toEqual({ life: 60 });
    await server.db.exec("UPDATE codes SET expires_at = expires_at - 61");
    await expectRefusal(await assistant.exchange(code));
  });
});

describe("a refresh token", () => {
  it("is replaced by every use", async () => {
    const first = await assistant.signIn();
    const second = (await (await assistant.refresh(first.refresh_token)).json()) as Tokens;
    expect(second.refresh_token).not.toBe(first.refresh_token);
    expect(await statusWith(second.access_token)).toBe(200);
    expect((await assistant.refresh(second.refresh_token)).status).toBe(200);
  });

  it("ends the whole sign-in when an old one comes back", async () => {
    const first = await assistant.signIn();
    const second = (await (await assistant.refresh(first.refresh_token)).json()) as Tokens;
    await expectRefusal(await assistant.refresh(first.refresh_token));
    expect(await statusWith(second.access_token)).toBe(401);
    await expectRefusal(await assistant.refresh(second.refresh_token));
  });

  it("works for a year after the owner typed the key, and not longer", async () => {
    const ageBy = (days: number) => server.db.exec(`UPDATE grants SET created_at = created_at - ${days * 86_400}`);
    const first = await assistant.signIn();
    await ageBy(364);
    const second = (await (await assistant.refresh(first.refresh_token)).json()) as Tokens;
    const { life } = (await server.db
      .prepare("SELECT max(expires_at - created_at) AS life FROM tokens JOIN grants ON id = grant_id WHERE used_at IS NULL")
      .first<{ life: number }>()) ?? { life: 0 };
    expect(life).toBe(365 * 86_400);
    await ageBy(1);
    await expectRefusal(await assistant.refresh(second.refresh_token));
  });

  it("belongs to one app, and an access token is none", async () => {
    const tokens = await assistant.signIn();
    await expectRefusal(await assistant.refresh(tokens.access_token));
    await expectRefusal(await assistant.refresh(tokens.refresh_token, { client_id: "app.other" }));
    expect(await statusWith(tokens.access_token)).toBe(401);
  });
});

describe("an access token", () => {
  it("ends after an hour, and the assistant hears why", async () => {
    const { access_token } = await assistant.signIn();
    await server.db.exec("UPDATE tokens SET expires_at = expires_at - 3601 WHERE kind = 'access'");
    const response = await ping(server, access_token);
    expect(response.status).toBe(401);
    expect(response.headers.get("WWW-Authenticate")).toContain('error="invalid_token"');
  });

  it("only works at the address it was issued for", async () => {
    const { access_token } = await assistant.signIn();
    expect((await ping(server, access_token, "https://other.test")).status).toBe(401);
  });

  it("can't be replaced by a refresh token, a device key or a stored hash", async () => {
    const { refresh_token } = await assistant.signIn();
    const stored = await server.db.prepare("SELECT hash FROM tokens WHERE kind = 'access'").first<{ hash: string }>();
    for (const token of [refresh_token, server.keys.phone, server.keys.extension, stored?.hash ?? ""]) {
      expect(await statusWith(token)).toBe(401);
    }
  });

  it("can't write or read rules on the device addresses", async () => {
    const { access_token } = await assistant.signIn();
    expect((await server.send("/v1/rules", asJson("GET", access_token))).status).toBe(401);
    expect((await server.send("/v1/data", asJson("DELETE", access_token))).status).toBe(401);
  });
});

describe("ending sign-ins", () => {
  it("signs out every assistant from the phone, and only from there", async () => {
    const { access_token, refresh_token } = await assistant.signIn();
    expect((await server.send("/v1/connections", asJson("DELETE", server.keys.extension))).status).toBe(403);
    expect(await statusWith(access_token)).toBe(200);
    expect((await server.send("/v1/connections", asJson("DELETE", server.keys.phone))).status).toBe(200);
    expect(await statusWith(access_token)).toBe(401);
    await expectRefusal(await assistant.refresh(refresh_token));
  });

  it("is part of deleting all data", async () => {
    const { access_token } = await assistant.signIn();
    await server.send("/v1/data", asJson("DELETE", server.keys.phone));
    expect(await statusWith(access_token)).toBe(401);
  });

  it("leaves nothing behind after the last token has expired", async () => {
    await assistant.signIn();
    await server.runNightlyCleaning(new Date(Date.now() + 89 * 86_400_000));
    expect(await server.db.prepare("SELECT count(*) AS n FROM grants").first()).toEqual({ n: 1 });
    await server.runNightlyCleaning(new Date(Date.now() + 91 * 86_400_000));
    expect(await server.db.prepare("SELECT count(*) AS n FROM grants").first()).toEqual({ n: 0 });
  });
});

it("stores and logs no code, token or key", async () => {
  const tokens = await assistant.signIn();
  const stored = JSON.stringify([
    (await server.db.prepare("SELECT * FROM tokens").all()).results,
    (await server.db.prepare("SELECT * FROM codes").all()).results,
    (await server.db.prepare("SELECT * FROM attempts").all()).results,
  ]);
  for (const secret of [tokens.access_token, tokens.refresh_token, server.keys.owner, "127.0.0.1"]) {
    expect(stored).not.toContain(secret);
    expect(server.log()).not.toContain(secret);
  }
});
