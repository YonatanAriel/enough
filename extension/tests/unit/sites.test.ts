import { describe, expect, it } from "vitest";
import { ownAddress, parsePage, parseSite, siteCovers, withoutCovered } from "../../src/core/sites";

describe("parseSite", () => {
  it.each([
    ["instagram.com", "instagram.com"],
    ["  WWW.Instagram.com ", "instagram.com"],
    ["https://m.facebook.com/groups?id=1#x", "m.facebook.com"],
    ["http://user:pass@example.com:8080/a", "example.com"],
    ["example.com.", "example.com"],
    ["www.co", "www.co"],
    ["דוגמה.co.il", "xn--6dbbec0c.co.il"],
    ["192.168.1.20", "192.168.1.20"],
  ])("reads %s", (input, site) => expect(parseSite(input)).toEqual({ site }));

  it.each(["", "instagram", "javascript:alert(1)", "ftp://example.com", "a b.com", "*.example.com", "file:///etc", "[::1]"])(
    "refuses %s",
    (input) => expect(parseSite(input)).toEqual({ problem: "invalid" }),
  );

  it("refuses an ending shared by many owners", () => {
    expect(parseSite("co.il")).toEqual({ problem: "tooBroad" });
    expect(parseSite("www.co.uk")).toEqual({ problem: "tooBroad" });
  });
});

describe("ownAddress", () => {
  it("names the site behind a page that it built by itself", () => {
    expect(ownAddress("blob:https://www.instagram.com/0b1c")).toBe("https://www.instagram.com/");
    expect(parsePage(ownAddress("blob:null/0b1c"))).toBeNull();
    expect(ownAddress("https://a.com/x")).toBe("https://a.com/x");
  });
});

describe("parsePage", () => {
  it("keeps only the host and the path", () => {
    expect(parsePage("https://www.youtube.com/shorts/abc?x=1#y")).toEqual({ host: "www.youtube.com", path: "/shorts/abc" });
  });
  it("sees through a trailing dot", () => expect(parsePage("https://example.com./a")?.host).toBe("example.com"));
  it.each([undefined, "", "chrome://settings", "about:blank", "javascript:1", "nonsense"])("ignores %s", (address) =>
    expect(parsePage(address)).toBeNull(),
  );
});

describe("covering", () => {
  it("covers subdomains but not look-alikes", () => {
    expect(siteCovers("instagram.com", "www.instagram.com")).toBe(true);
    expect(siteCovers("instagram.com", "notinstagram.com")).toBe(false);
    expect(siteCovers("instagram.com", "instagram.com.evil.com")).toBe(false);
  });
  it("drops a site that a broader one covers", () => {
    expect(withoutCovered(["youtube.com", "music.youtube.com", "x.com"])).toEqual(["youtube.com", "x.com"]);
  });
});
