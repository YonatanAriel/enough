/** A silent video can be watched this long without a touch. After that the owner probably left. */
const WATCHES_FOR_S = 15 * 60;
/** A page that is stuck never answers, and the blocking must not wait for it. */
const ANSWER_WITHIN_MS = 1_000;

/** Is someone watching a video in this tab, though there is no sound and nobody touches the computer? */
export async function watchesVideo(tabId: number): Promise<boolean> {
  if ((await chrome.idle.queryState(WATCHES_FOR_S)) !== "active") return false;
  const noAnswer = new Promise<boolean>((done) => setTimeout(() => done(false), ANSWER_WITHIN_MS));
  const answer = chrome.scripting
    .executeScript({ target: { tabId }, injectImmediately: true, func: videoPlays })
    .then(([page]) => page?.result === true)
    .catch(() => false);
  return Promise.race([answer, noAnswer]);
}

/** Runs inside the page, so it can use nothing from outside this function. */
function videoPlays(): boolean {
  return [...document.querySelectorAll("video")].some((video) => {
    const { top, bottom, width } = video.getBoundingClientRect();
    const onScreen = width > 0 && bottom > 0 && top < innerHeight;
    return onScreen && !video.paused && !video.ended && video.readyState >= video.HAVE_CURRENT_DATA;
  });
}
