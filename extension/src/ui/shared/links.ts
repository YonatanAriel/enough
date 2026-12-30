/** Opens the settings page, at a rule when one is given. */
export async function openSettings(place: "" | "new" | `rule/${string}` = ""): Promise<void> {
  await chrome.tabs.create({ url: chrome.runtime.getURL(`options.html${place && `#${place}`}`) });
}
