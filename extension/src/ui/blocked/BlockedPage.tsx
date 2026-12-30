import { blockOf } from "../../core/decide";
import { joinPolicy } from "../../core/policy";
import { DayBand } from "../shared/DayBand";
import { LanguageButton, TextsProvider } from "../shared/texts";
import { useNow, useSaved } from "../shared/use-saved";
import { BlockText } from "./BlockText";
import { OpenText } from "./OpenText";
import type { Target } from "./target";
import { isKnown, useGate } from "./use-gate";

export function BlockedPage({ target }: { target: Target | null }) {
  const saved = useSaved("on", "language", "laptopRules", "phone", "usage");
  const now = useNow(5_000);
  const facts = saved && { policy: joinPolicy(saved.laptopRules, saved.phone?.rules ?? null), usage: saved.usage, now };
  const settled = useGate(target, facts, saved?.on ?? true);
  if (!saved || !facts || !settled) return null;

  const block = saved.on && target ? blockOf(target.page, facts) : null;
  return (
    <TextsProvider language={saved.language}>
      <main class="blocked">
        <header class="blocked-head">
          <LanguageButton language={saved.language} />
        </header>
        {block && target ? (
          <BlockText block={block} host={target.page.host} now={now} />
        ) : (
          <OpenText target={target && isKnown(target, facts) ? target : null} />
        )}
        <DayBand facts={facts} />
      </main>
    </TextsProvider>
  );
}
