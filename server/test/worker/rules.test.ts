import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";
import { sampleRules, sampleSync } from "../sampleSync.ts";
import { asJson, startServer, type TestServer } from "./testServer.ts";

let server: TestServer;
beforeAll(async () => void (server = await startServer()));
afterAll(() => server.stop());
beforeEach(() => server.empty());

const sync = (body: unknown) => server.send("/v1/sync", asJson("POST", server.keys.phone, body));
const getRules = (key: string | null, headers: Record<string, string> = {}) =>
  server.send("/v1/rules", { headers: { ...(key === null ? {} : { Authorization: `Bearer ${key}` }), ...headers } });

const withSites = (sites: string[]) => {
  const { rules, ...others } = sampleRules();
  return { ...others, rules: rules.map((rule) => ({ ...rule, apps: [], sites })) };
};

describe("the rules for the extension", () => {
  it("hold the sites that belong to the apps, but not the apps", async () => {
    await sync(sampleSync());
    const response = await getRules(server.keys.extension);
    expect(response.status).toBe(200);
    expect(await response.json()).toEqual(withSites(["news.example", "instagram.com"]));
  });

  it("leave those sites out when the rule says so", async () => {
    const rules = sampleRules();
    rules.rules = rules.rules.map((rule) => ({ ...rule, includeCompanionSites: false }));
    await sync({ ...sampleSync(), rules });
    const expected = withSites(["news.example"]).rules.map((rule) => ({ ...rule, includeCompanionSites: false }));
    expect(await (await getRules(server.keys.extension)).json()).toEqual({ ...rules, rules: expected });
  });

  it("are only sent again after a change", async () => {
    await sync(sampleSync());
    const tag = (await getRules(server.keys.extension)).headers.get("ETag") ?? "";
    for (const known of [tag, `W/${tag}`, `"other", ${tag}`]) {
      const response = await getRules(server.keys.extension, { "If-None-Match": known });
      expect(response.status).toBe(304);
      expect(await response.text()).toBe("");
    }
    await sync({ ...sampleSync(), rules: { ...sampleRules(), paused: true } });
    expect((await getRules(server.keys.extension, { "If-None-Match": tag })).status).toBe(200);
  });

  it("don't exist before the first sync", async () => {
    expect((await getRules(server.keys.extension)).status).toBe(404);
  });

  it("are for the extension's key only", async () => {
    await sync(sampleSync());
    expect((await getRules(null)).status).toBe(401);
    expect((await getRules("a-wrong-key-that-is-long-enough")).status).toBe(401);
    expect((await getRules(server.keys.phone)).status).toBe(403);
  });
});
