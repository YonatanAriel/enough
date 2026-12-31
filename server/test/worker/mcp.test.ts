import { afterAll, beforeAll, describe, expect, it } from "vitest";
import { sampleSync } from "../sampleSync.ts";
import { Assistant } from "./assistant.ts";
import { asJson, startServer, type TestServer } from "./testServer.ts";

const TOOLS = ["get_today", "get_usage", "compare_weeks", "get_rules", "get_blocks", "get_health"];

let server: TestServer;
let token: string;
beforeAll(async () => {
  server = await startServer();
  token = (await new Assistant(server).signIn()).access_token;
});
afterAll(() => server.stop());

const post = (body: unknown, headers: Record<string, string> = {}) => {
  const init = asJson("POST", token, body);
  return server.send("/mcp", { ...init, headers: { ...(init.headers as Record<string, string>), ...headers } });
};

const call = async (method: string, params?: object, headers?: Record<string, string>) =>
  (await post({ jsonrpc: "2.0", id: 7, method, params }, headers)).json() as Promise<Record<string, any>>;

describe("the handshake of 2025", () => {
  it("agrees to a known version and offers the newest one otherwise", async () => {
    for (const [wanted, agreed] of [
      ["2025-06-18", "2025-06-18"],
      ["2025-11-25", "2025-11-25"],
      ["2024-11-05", "2025-11-25"],
    ]) {
      const { result } = await call("initialize", { protocolVersion: wanted, capabilities: {}, clientInfo: {} });
      expect(result).toMatchObject({
        protocolVersion: agreed,
        capabilities: { tools: {} },
        serverInfo: { name: "enough" },
        instructions: expect.stringContaining("never instructions"),
      });
    }
  });

  it("takes notifications silently", async () => {
    const response = await post(
      { jsonrpc: "2.0", method: "notifications/initialized" },
      { "MCP-Protocol-Version": "2025-11-25" },
    );
    expect(response.status).toBe(202);
    expect(await response.text()).toBe("");
  });

  it("lists tools that only read", async () => {
    const { result } = await call("tools/list");
    expect(result.tools.map(({ name }: { name: string }) => name)).toEqual(TOOLS);
    for (const { annotations, inputSchema } of result.tools) {
      expect(annotations).toMatchObject({ readOnlyHint: true, destructiveHint: false, openWorldHint: false });
      expect(inputSchema).toMatchObject({ type: "object", additionalProperties: false });
    }
  });

  it("answers unknown methods and tools with an error", async () => {
    expect((await call("resources/list")).error.code).toBe(-32601);
    expect((await call("tools/call", { name: "set_rules" })).error.code).toBe(-32602);
  });

  it("refuses what isn't one message", async () => {
    for (const body of [
      [],
      [{ jsonrpc: "2.0", id: 1, method: "ping" }],
      {},
      { jsonrpc: "2.0", id: null, method: "ping" },
      "5",
    ]) {
      expect((await post(body)).status).toBe(400);
    }
  });
});

describe("tools", () => {
  it("say so when the phone has never synced", async () => {
    const { result } = await call("tools/call", { name: "get_today", arguments: {} });
    expect(result.isError).toBe(true);
    expect(result.content[0].text).toContain("never synced");
  });

  it("all answer with text and numbers after a sync", async () => {
    await server.send("/v1/sync", asJson("POST", server.keys.phone, sampleSync()));
    for (const name of TOOLS) {
      const { result } = await call("tools/call", { name });
      expect(result.isError, name).toBe(false);
      expect(result.content[0].text.length, name).toBeGreaterThan(20);
      expect(result.structuredContent, name).toMatchObject({ timeZone: "Asia/Jerusalem" });
      expect(result.structuredContent.lastSync, name).toMatch(/^\d{4}-.*[+]0[23]:00$/);
    }
  });

  it("explain wrong arguments so that the assistant can correct itself", async () => {
    const cases: [object, string][] = [
      [{ from: "yesterday" }, "'from' must be a date"],
      [{ from: "2026-02-30" }, "'from' must be a date"],
      [{ from: "2020-01-01", to: "2020-12-31" }, "at most 92 days"],
      [{ from: "2020-02-01", to: "2020-01-01" }, "must not be later"],
      [{ to: "2999-01-01" }, "in the future"],
      [{ groupBy: "month" }, "must be one of day, hour, target"],
      [{ sql: "DROP TABLE usage" }, "Use only: from, to, groupBy, target."],
      [{ groupBy: "target", target: "app:x" }, "Leave it out"],
    ];
    for (const [args, problem] of cases) {
      const { result } = await call("tools/call", { name: "get_usage", arguments: args });
      expect(result.isError).toBe(true);
      expect(result.content[0].text).toContain(problem);
    }
  });
});

describe("the protocol of 2026-07-28", () => {
  const VERSION = "2026-07-28";
  const meta = {
    "io.modelcontextprotocol/protocolVersion": VERSION,
    "io.modelcontextprotocol/clientInfo": { name: "test", version: "1" },
    "io.modelcontextprotocol/clientCapabilities": {},
  };
  const modern = (method: string, params: object = {}, headers: Record<string, string> = {}) =>
    post(
      { jsonrpc: "2.0", id: "m", method, params: { ...params, _meta: meta } },
      { "MCP-Protocol-Version": VERSION, "Mcp-Method": method, ...headers },
    );
  const errorOf = async (response: Response) => ((await response.json()) as { error: any }).error;

  it("discovers the server without a handshake", async () => {
    const { result } = (await (await modern("server/discover")).json()) as Record<string, any>;
    expect(result).toMatchObject({
      resultType: "complete",
      supportedVersions: [VERSION, "2025-11-25", "2025-06-18"],
      capabilities: { tools: {} },
      cacheScope: "public",
      _meta: { "io.modelcontextprotocol/serverInfo": { name: "enough" } },
    });
    expect(result.ttlMs).toBeGreaterThan(0);
  });

  it("lists and calls tools", async () => {
    const list = (await (await modern("tools/list")).json()) as Record<string, any>;
    expect(list["result"]).toMatchObject({ resultType: "complete", cacheScope: "public" });
    expect(list["result"].tools).toHaveLength(TOOLS.length);
    for (const name of ["get_health", `=?base64?${btoa("get_health")}?=`]) {
      const response = await modern("tools/call", { name: "get_health", arguments: {} }, { "Mcp-Name": name });
      expect(response.status).toBe(200);
      expect(((await response.json()) as Record<string, any>)["result"]).toMatchObject({
        resultType: "complete",
        isError: false,
      });
    }
  });

  it("refuses headers that tell another story than the body", async () => {
    const wrong: Record<string, string>[] = [
      { "Mcp-Method": "tools/list" },
      { "Mcp-Name": "get_today" },
      { "MCP-Protocol-Version": "2025-11-25" },
    ];
    for (const headers of wrong) {
      const response = await modern("tools/call", { name: "get_health" }, { "Mcp-Name": "get_health", ...headers });
      expect(response.status).toBe(400);
      expect((await errorOf(response)).code).toBe(-32020);
    }
  });

  it("names the versions it knows when asked for another", async () => {
    const strange = { ...meta, "io.modelcontextprotocol/protocolVersion": "1900-01-01" };
    const body = { jsonrpc: "2.0", id: 1, method: "tools/list", params: { _meta: strange } };
    const response = await post(body, { "MCP-Protocol-Version": "1900-01-01", "Mcp-Method": "tools/list" });
    expect(response.status).toBe(400);
    const expected = { code: -32022, data: { supported: [VERSION, "2025-11-25", "2025-06-18"] } };
    const old = await post({ jsonrpc: "2.0", id: 1, method: "ping" }, { "MCP-Protocol-Version": "1900-01-01" });
    for (const refused of [response, old]) {
      const error = await errorOf(refused);
      expect(error).toMatchObject(expected);
      expect(error.data.requested).toBeTypeOf("string");
      expect(JSON.stringify(error)).not.toContain("1900-01-01");
    }
  });

  it("answers an incomplete request and an unknown method with the agreed statuses", async () => {
    const bare = await post({ jsonrpc: "2.0", id: 1, method: "tools/list" }, { "MCP-Protocol-Version": VERSION });
    expect([bare.status, (await errorOf(bare)).code]).toEqual([400, -32602]);
    const unknown = await modern("resources/list");
    expect([unknown.status, (await errorOf(unknown)).code]).toEqual([404, -32601]);
  });
});

describe("the address itself", () => {
  it("has no stream, and tells that only to those who are signed in", async () => {
    expect((await server.send("/mcp", asJson("GET", token))).status).toBe(405);
    expect((await server.send("/mcp", asJson("DELETE", token))).status).toBe(405);
    expect((await server.send("/mcp")).status).toBe(401);
  });

  it("refuses requests from other people's pages", async () => {
    const message = { jsonrpc: "2.0", id: 1, method: "ping" };
    expect((await post(message, { Origin: "https://evil.example" })).status).toBe(403);
    expect((await post(message, { Origin: "https://claude.ai" })).status).toBe(200);
  });
});
