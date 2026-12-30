import type { Block } from "../../core/decide";
import type { Messages } from "../../i18n";
import { clockOf, dayText } from "../../i18n/format";
import { openSettings } from "../shared/links";
import { ruleName } from "../shared/rule-text";
import { siteName } from "../shared/site-name";
import { useTexts } from "../shared/texts";

export function BlockText({ block, host, now }: { block: Block; host: string; now: number }) {
  const messages = useTexts();
  const { blocked, sections } = messages;
  const site = siteName(host.replace(/^www\./, ""));

  if (block.kind === "section") {
    const { id, home, site: sectionSite } = block.section;
    return (
      <section class="blocked-text">
        <h1>{blocked.bySection(sections.names[id])}</h1>
        <p>{blocked.sectionHint(sectionSite)}</p>
        <a class="main-button" href={home}>
          {blocked.backTo(sectionSite)}
        </a>
      </section>
    );
  }
  const fromPhone = block.rule.origin === "phone";
  return (
    <section class="blocked-text">
      <h1>{headline(block, site, messages)}</h1>
      <OpeningTime until={block.until} now={now} />
      <p>{fromPhone ? blocked.fromPhone : blocked.byRule(ruleName(block.rule))}</p>
      <div class="blocked-actions">
        <button type="button" class="main-button" autofocus onClick={() => void openCleanTab()}>
          {blocked.cleanTab}
        </button>
        {!fromPhone && (
          <button type="button" class="link-button" onClick={() => void openSettings(`rule/${block.rule.id}`)}>
            {blocked.changeRule}
          </button>
        )}
      </div>
    </section>
  );
}

function OpeningTime({ until, now }: { until: number | null; now: number }) {
  const messages = useTexts();
  if (until === null) return <p class="blocked-always">{messages.blocked.always}</p>;
  const day = dayText(until, now, messages);
  return (
    <p class="blocked-until">
      <span>{day ? messages.blocked.opensOn(day) : messages.blocked.opensAt}</span>
      <time class="big-time" dir="ltr">
        {clockOf(until)}
      </time>
    </p>
  );
}

function headline(block: Exclude<Block, { kind: "section" }>, site: string, { blocked }: Messages): string {
  if (block.kind === "hours") return blocked.byHours(site);
  const together = block.rule.limit?.shared && block.rule.sites.length > 1;
  return together ? blocked.bySharedLimit(ruleName(block.rule)) : blocked.byLimit(site);
}

async function openCleanTab(): Promise<void> {
  await chrome.tabs.update({ url: "chrome://newtab/" });
}
