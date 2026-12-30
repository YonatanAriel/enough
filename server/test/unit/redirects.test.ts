import { describe, expect, it } from "vitest";
import type { Env } from "../../src/env.ts";
import { makeClientId, readClientId } from "../../src/oauth/clientId.ts";
import { isAcceptable, isRegistered } from "../../src/oauth/redirects.ts";

const LISTED = "https://assistant.example/callback";
const env = { ALLOWED_REDIRECT_URIS: [LISTED, "http://plain.example/callback"] } as Env;

describe("a sign-in may be sent", () => {
  it.each([LISTED, "http://localhost:3118/callback", "http://127.0.0.1/", "http://[::1]:9/x"])("to %s", (uri) => {
    expect(isAcceptable(uri, env)).toBe(true);
  });

  it.each([
    "",
    "https://assistant.example/callback/",
    "https://assistant.example/callback?x=1",
    "https://evil.example/callback",
    "http://plain.example/callback",
    "https://localhost/callback",
    "http://localhost.evil.example/",
    "http://localhost@evil.example/",
    "http://user@localhost/",
    "http://localhost/#part",
    "javascript:alert(1)",
    "app://callback",
  ])("but not to %s", (uri) => expect(isAcceptable(uri, env)).toBe(false));
});

describe("an address matches its registration", () => {
  it("exactly, except for the port on this computer", () => {
    expect(isRegistered("http://localhost:5000/callback", ["http://localhost/callback"])).toBe(true);
    expect(isRegistered("http://127.0.0.1:5000/callback", ["http://localhost/callback"])).toBe(false);
    expect(isRegistered("http://localhost:5000/other", ["http://localhost/callback"])).toBe(false);
    expect(isRegistered("https://a.example:444/", ["https://a.example/"])).toBe(false);
  });
});

describe("a client id", () => {
  it("carries its own registration", () => {
    const client = { name: "עוזר “x”", redirectUris: [LISTED] };
    expect(readClientId(makeClientId(client))).toMatchObject(client);
  });

  it("is refused when it was made by hand", () => {
    const encoded = (value: unknown) => `app.${btoa(JSON.stringify(value)).replaceAll("=", "")}`;
    for (const id of ["", "app.", "app.%%", encoded({ a: 1 }), encoded(["x", 5]), "https://a.example/client"]) {
      expect(readClientId(id), id).toBeNull();
    }
    expect(readClientId(`app.${"A".repeat(4000)}`)).toBeNull();
  });
});
