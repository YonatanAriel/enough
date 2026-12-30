import { useEffect, useState } from "preact/hooks";
import { blockOf } from "../../core/decide";
import { joinPolicy } from "../../core/policy";
import { ask } from "../../messages";
import { siteName } from "../../site-name/site-name";
import { DayBand } from "../shared/DayBand";
import { LanguageButton, TextsProvider } from "../shared/texts";
import { useNow, useSaved } from "../shared/use-saved";
import { BlockText } from "./BlockText";
import { OpenText } from "./OpenText";
import { knownSite, type Target } from "./target";

export function BlockedPage({ target }: { target: Target | null }) {
  const saved = useSaved("on", "language", "laptopRules", "phone", "usage");
  const now = useNow(5_000);
  const facts = saved && { policy: joinPolicy(saved.laptopRules, saved.phone?.rules ?? null), usage: saved.usage, now };
  // Chrome can still hold last night's block when it opens in the morning, so look again first.
  const [fresh, setFresh] = useState(false);
  useEffect(() => void ask("look").finally(() => setFresh(true)), []);
  if (!saved || !facts || !fresh) return null;

  const block = saved.on && target ? blockOf(target.page, facts) : null;
  const site = target && knownSite(target, facts.policy);
  return (
    <TextsProvider language={saved.language}>
      <main class="blocked">
        <header class="blocked-head">
          <LanguageButton language={saved.language} />
        </header>
        {block && site ? (
          <BlockText block={block} site={siteName(site)} now={now} />
        ) : (
          <OpenText address={target?.address ?? ""} site={site && siteName(site)} />
        )}
        <DayBand facts={facts} />
      </main>
    </TextsProvider>
  );
}
