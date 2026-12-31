import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";
import { countWrongTry } from "../../src/oauth/attempts.ts";
import { Assistant } from "./assistant.ts";
import { startServer, type TestServer } from "./testServer.ts";

const NOW = 1_800_000_000;
const PER_ADDRESS = 10;
const FOR_EVERYONE = 200;

let server: TestServer;
beforeAll(async () => void (server = await startServer()));
afterAll(() => server.stop());
beforeEach(() => server.empty());

const tryFrom = (ip: string, now = NOW) =>
  countWrongTry(server.db, new Request("https://enough.test", { headers: { "CF-Connecting-IP": ip } }), now);

const counts = async () => {
  const { results } = await server.db.prepare("SELECT who, count FROM attempts").all<{ who: string; count: number }>();
  const everyone = results.find(({ who }) => who === "everyone")?.count ?? 0;
  const addresses = results.filter(({ who }) => who !== "everyone");
  return { everyone, addresses: addresses.length, highest: Math.max(0, ...addresses.map(({ count }) => count)) };
};

describe("wrong tries at the same moment", () => {
  it("from one address are counted up to its limit", async () => {
    const answers = await Promise.all(Array.from({ length: 300 }, () => tryFrom("192.0.2.1")));
    expect(answers.filter(Boolean)).toHaveLength(PER_ADDRESS);
    expect(await counts()).toEqual({ everyone: PER_ADDRESS, addresses: 1, highest: PER_ADDRESS });
  });

  it("from many addresses are counted up to the limit for everyone", async () => {
    const answers = await Promise.all(Array.from({ length: 1000 }, (_, i) => tryFrom(`10.0.${i >> 8}.${i & 255}`)));
    expect(answers.filter(Boolean)).toHaveLength(FOR_EVERYONE);
    expect(await counts()).toEqual({ everyone: FOR_EVERYONE, addresses: FOR_EVERYONE, highest: 1 });
  }, 60_000);

  it("sent to the page itself stay within the limit too, and the right key still works", async () => {
    const assistant = new Assistant(server);
    await assistant.register();
    const pages = await Promise.all(Array.from({ length: 60 }, () => assistant.allow("wrong")));
    expect(pages.filter(({ status }) => status === 403)).toHaveLength(PER_ADDRESS);
    expect(pages.filter(({ status }) => status === 429)).toHaveLength(50);
    expect((await assistant.allow(server.keys.owner)).status).toBe(200);
  });
});

it("a try over the limit writes nothing, and the next quarter of an hour starts from one", async () => {
  for (let i = 0; i < PER_ADDRESS; i++) await tryFrom("192.0.2.1");
  const before = await counts();
  expect(await tryFrom("192.0.2.1", NOW + 899)).toBe(false);
  expect(await counts()).toEqual(before);
  expect(await tryFrom("192.0.2.1", NOW + 900)).toBe(true);
  expect(await counts()).toEqual({ everyone: 1, addresses: 1, highest: 1 });
});
