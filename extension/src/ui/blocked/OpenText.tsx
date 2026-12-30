import { useTexts } from "../shared/texts";

/** Shown when nothing blocks the page any more. It says so quietly and never jumps to the site by itself. */
export function OpenText({ address, site }: { address: string; site: string | null }) {
  const { blocked } = useTexts();
  if (!site) {
    return (
      <section class="blocked-text">
        <h1>{blocked.nothing}</h1>
      </section>
    );
  }
  return (
    <section class="blocked-text">
      <h1>{blocked.openNow(site)}</h1>
      <a class="plain-button" href={address}>
        {blocked.openSite(site)}
      </a>
    </section>
  );
}
