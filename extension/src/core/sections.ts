import { siteCovers } from "./sites";
import type { Page, SectionId } from "./types";

export interface Section {
  id: SectionId;
  site: string;
  /** First part of the path. A single Reel ("/reel/…" on Instagram) is left out on purpose: it stays open. */
  folders: string[];
  home: string;
}

export const SECTIONS: Section[] = [
  { id: "INSTAGRAM_REELS", site: "instagram.com", folders: ["reels"], home: "https://www.instagram.com/" },
  { id: "INSTAGRAM_STORIES", site: "instagram.com", folders: ["stories"], home: "https://www.instagram.com/" },
  { id: "FACEBOOK_REELS", site: "facebook.com", folders: ["reel", "reels"], home: "https://www.facebook.com/" },
  { id: "FACEBOOK_STORIES", site: "facebook.com", folders: ["stories"], home: "https://www.facebook.com/" },
  { id: "YOUTUBE_SHORTS", site: "youtube.com", folders: ["shorts"], home: "https://www.youtube.com/" },
];

export function sectionOf(page: Page): Section | undefined {
  const folder = firstFolder(page.path);
  return SECTIONS.find((section) => siteCovers(section.site, page.host) && section.folders.includes(folder));
}

/** Also for "//shorts" and "/%73horts": servers read those the same way. */
function firstFolder(path: string): string {
  const folder = path.split("/").find((part) => part !== "") ?? "";
  try {
    return decodeURIComponent(folder).toLowerCase();
  } catch {
    return folder.toLowerCase();
  }
}

export function sectionsById(ids: SectionId[]): Section[] {
  return SECTIONS.filter((section) => ids.includes(section.id));
}
