/** What the screens may ask the background for. */
export type Request = "look" | "sync" | "returnUnusedAccess" | "returnUnusedAccessSoon";

const REQUESTS: readonly Request[] = ["look", "sync", "returnUnusedAccess", "returnUnusedAccessSoon"];

export async function ask(request: Request): Promise<void> {
  await chrome.runtime.sendMessage(request);
}

export function onAsk(answer: (request: Request) => Promise<void>): void {
  chrome.runtime.onMessage.addListener((message, sender, done) => {
    if (sender.id !== chrome.runtime.id || !REQUESTS.includes(message)) return false;
    answer(message)
      .catch(console.error)
      .finally(() => done());
    // Keeps the line open until the answer is ready.
    return true;
  });
}
