import { describe, expect, it } from "vitest";
import { decodeConnection, encodeConnection } from "../../scripts/connectionCode.ts";
import { newKeys } from "../../scripts/newKeys.ts";
import { sameText, sha256Hex } from "../../src/crypto/digest.ts";
import { isOwnerKey } from "../../src/oauth/ownerKey.ts";

describe("the keys from setup", () => {
  it("are long, different every time, and match their hashes", async () => {
    const [first, second] = [await newKeys(), await newKeys()];
    expect(first.owner).toMatch(/^([0-9A-HJKMNP-TV-Z]{5}-){4}[0-9A-HJKMNP-TV-Z]{5}$/);
    expect(first.phone).toMatch(/^[A-Za-z0-9_-]{43}$/);
    expect(
      new Set([first.owner, first.phone, first.extension, second.owner, second.phone, second.extension]).size,
    ).toBe(6);
    expect(first.hashes.PHONE_KEY_HASH).toBe(await sha256Hex(first.phone));
  });

  it("let the owner type theirs in any way", async () => {
    const hash = await sha256Hex("A0A0A1A1A2A3A4A5A6A7A8A9B");
    expect(await isOwnerKey(" aoaoa-iaLa2-a3a4a 5a6a7-a8a9b", hash)).toBe(true);
    expect(await isOwnerKey("A0A0A-1A1A2-A3A4A-5A6A7-A8A9C", hash)).toBe(false);
    expect(await isOwnerKey("", hash)).toBe(false);
  });

  it("open nothing when the server has no hash yet", async () => {
    expect(await isOwnerKey("", undefined)).toBe(false);
  });
});

it("a connection code holds the address and the key", () => {
  const connection = { url: "https://enough.test", key: "קey/+?" };
  const code = encodeConnection(connection);
  expect(code).toMatch(/^[A-Za-z0-9_-]+$/);
  expect(decodeConnection(code)).toEqual(connection);
});

it("texts are only the same when every letter is", () => {
  expect(sameText("abc", "abc")).toBe(true);
  for (const other of ["abd", "ab", "abcabc", "", "abcd"]) expect(sameText("abc", other), other).toBe(false);
  expect(sameText("", "a")).toBe(false);
});
