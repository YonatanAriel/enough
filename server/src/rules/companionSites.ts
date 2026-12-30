/** Websites that show the same thing as an app. Keep equal to CompanionSites.kt; a test compares the two. */
const COMPANION_SITES: Record<string, readonly string[]> = {
  "com.instagram.android": ["instagram.com"],
  "com.instagram.barcelona": ["threads.net", "threads.com"],
  "com.facebook.katana": ["facebook.com", "fb.com", "fb.watch"],
  "com.facebook.lite": ["facebook.com", "fb.com", "fb.watch"],
  "org.telegram.messenger": ["web.telegram.org", "t.me"],
  "org.telegram.messenger.web": ["web.telegram.org", "t.me"],
  "org.thunderdog.challegram": ["web.telegram.org", "t.me"],
  "com.google.android.youtube": ["youtube.com", "youtu.be"],
  "com.zhiliaoapp.musically": ["tiktok.com"],
  "com.twitter.android": ["x.com", "twitter.com"],
  "com.reddit.frontpage": ["reddit.com"],
  "com.snapchat.android": ["snapchat.com"],
  "com.pinterest": ["pinterest.com"],
  "com.linkedin.android": ["linkedin.com"],
  "com.whatsapp": ["web.whatsapp.com"],
  "com.netflix.mediaclient": ["netflix.com"],
  "tv.twitch.android.app": ["twitch.tv"],
  "com.discord": ["discord.com"],
};

export function companionSitesOf(app: string): readonly string[] {
  return Object.hasOwn(COMPANION_SITES, app) ? (COMPANION_SITES[app] ?? []) : [];
}
