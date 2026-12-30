import { afterAll, beforeAll, describe, expect, it } from "vitest";
import { sampleSync } from "../sampleSync.ts";
import { asJson, startServer, type TestServer } from "./testServer.ts";

let server: TestServer;
beforeAll(async () => void (server = await startServer()));
afterAll(() => server.stop());

describe("every answer", () => {
  it("carries the protective headers and no CORS permission", async () => {
    for (const path of ["/", "/v1/rules", "/mcp", "/oauth/authorize", "/.well-known/oauth-authorization-server"]) {
      const { headers } = await server.send(path, { headers: { Accept: "*/*" } });
      expect(headers.get("X-Content-Type-Options")).toBe("nosniff");
      expect(headers.get("X-Frame-Options")).toBe("DENY");
      expect(headers.get("Cache-Control")).toBe("no-store");
      expect(headers.get("Strict-Transport-Security")).toContain("max-age=");
      expect(headers.get("Content-Security-Policy")).toContain("frame-ancestors 'none'");
      expect(headers.has("Access-Control-Allow-Origin")).toBe(false);
    }
  });
});

describe("a request is refused", () => {
  it("at an unknown address, also at names every object has", async () => {
    for (const path of ["/", "/v1/sync/", "/constructor", "/__proto__"]) {
      expect((await server.send(path)).status).toBe(404);
    }
  });

  it("with a method the address doesn't have", async () => {
    const response = await server.send("/v1/sync");
    expect(response.status).toBe(405);
    expect(response.headers.get("Allow")).toBe("POST");
  });

  it("over plain http, except on this computer", async () => {
    const plain = await startServer("http");
    const init = asJson("POST", plain.keys.phone, sampleSync());
    const [remote, local] = ["http://enough.test", "http://localhost:8787"];
    expect((await plain.send("/v1/sync", init, remote)).status).toBe(403);
    expect((await plain.send("/v1/sync", init, local)).status).toBe(200);
    await plain.stop();
  });
});

it("hides what went wrong inside, in the answer and in the log", async () => {
  await server.db.exec("ALTER TABLE phone RENAME TO away");
  const response = await server.send("/v1/sync", asJson("POST", server.keys.phone, sampleSync()));
  await server.db.exec("ALTER TABLE away RENAME TO phone");
  expect(response.status).toBe(503);
  expect(await response.json()).toEqual({ error: "temporarily_unavailable" });
  expect(server.log()).toContain("POST /v1/sync failed");
  for (const secret of [server.keys.phone, "instagram", "Jerusalem", "no such table"]) {
    expect(server.log()).not.toContain(secret);
  }
});
