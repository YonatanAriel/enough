import type { Page } from "./types";

export type SiteProblem = "invalid" | "tooBroad";
export type SiteResult = { site: string } | { problem: SiteProblem };

const HOST = /^[a-z0-9_-]+(\.[a-z0-9_-]+)+$/;
/** Endings shared by many owners, such as co.il. Blocking one would block half the web. */
const SHARED_ENDING = /^(ac|co|com|edu|gov|idf|k12|muni|net|org)\.[a-z]{2}$/;

/** Turns what a person types or pastes ("https://www.Example.com/page") into a site ("example.com"). */
export function parseSite(input: string): SiteResult {
  const text = input.trim();
  const host = hostOf(/^[a-z][a-z0-9+.-]*:\/\//i.test(text) ? text : `https://${text}`);
  if (!host) return { problem: "invalid" };

  const site = host.replace(/^www\.(?=.*\.)/, "");
  if (!HOST.test(site)) return { problem: "invalid" };
  if (SHARED_ENDING.test(site)) return { problem: "tooBroad" };
  return { site };
}

/** A page that a site built by itself has an address like blob:https://example.com/0b1c. It counts as the site's home page. */
export function ownAddress(address: string | undefined): string | undefined {
  return address?.startsWith("blob:") && URL.canParse(address) ? `${new URL(address).origin}/` : address;
}

export function parsePage(address: string | undefined): Page | null {
  const host = address ? hostOf(address) : null;
  if (!address || !host) return null;
  return { host, path: new URL(address).pathname };
}

export function siteCovers(site: string, host: string): boolean {
  return host === site || host.endsWith(`.${site}`);
}

/** Drops sites that a broader one in the same list already covers, so shared time isn't counted twice. */
export function withoutCovered(sites: string[]): string[] {
  const all = new Set(sites);
  return sites.filter((site) => !parentsOf(site).some((parent) => all.has(parent)));
}

/** "a.b.com" lies under "b.com" and "com". */
function parentsOf(site: string): string[] {
  const labels = site.split(".");
  return labels.slice(1).map((_, index) => labels.slice(index + 1).join("."));
}

function hostOf(address: string): string | null {
  if (!URL.canParse(address)) return null;
  const url = new URL(address);
  if (url.protocol !== "https:" && url.protocol !== "http:") return null;
  // "example.com." is the same place as "example.com", and a known way around blockers.
  return url.hostname.replace(/\.$/, "") || null;
}
