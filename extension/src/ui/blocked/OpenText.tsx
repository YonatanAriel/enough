import { siteName } from "../shared/site-name";
import { useTexts } from "../shared/texts";
import type { Target } from "./target";

/** Shown when the block has ended while this page was open. It says so quietly and doesn't jump back by itself. */
export function OpenText({ target }: { target: Target | null }) {
  const { blocked } = useTexts();
  if (!target) {
    return (
      <section class="blocked-text">
        <h1>{blocked.nothing}</h1>
      </section>
    );
  }
  const site = siteName(target.page.host.replace(/^www\./, ""));
  return (
    <section class="blocked-text">
      <h1>{blocked.openNow(site)}</h1>
      <a class="plain-button" href={target.address}>
        {blocked.openSite(site)}
      </a>
    </section>
  );
}
