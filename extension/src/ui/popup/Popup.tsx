import { joinPolicy } from "../../core/policy";
import { sitesOf } from "../../storage/access";
import { DayBand } from "../shared/DayBand";
import { openSettings } from "../shared/links";
import { LanguageButton, TextsProvider, useTexts } from "../shared/texts";
import { useMissingAccess } from "../shared/use-access";
import { useNow, useSaved } from "../shared/use-saved";
import { Notices } from "./Notices";
import { PowerSwitch } from "./PowerSwitch";
import { RuleRows } from "./RuleRows";

export function Popup() {
  const saved = useSaved("on", "language", "laptopRules", "phone", "usage");
  const now = useNow(5_000);
  const policy = saved && joinPolicy(saved.laptopRules, saved.phone?.rules ?? null);
  const missing = useMissingAccess(policy ? sitesOf(policy) : []);
  if (!saved || !policy) return null;

  const facts = { policy, usage: saved.usage, now };
  return (
    <TextsProvider language={saved.language}>
      <main class="popup">
        <header class="popup-head">
          <Brand />
          <LanguageButton language={saved.language} />
        </header>
        <PowerSwitch on={saved.on} />
        {saved.on && <DayBand facts={facts} />}
        {saved.on && <Notices missing={missing} phoneProblem={saved.phone?.problem ?? null} />}
        {saved.on && <RuleRows facts={facts} missing={missing} />}
        <SettingsButton empty={policy.rules.length === 0} />
      </main>
    </TextsProvider>
  );
}

const Brand = () => <h1 class="brand">{useTexts().appName}</h1>;

function SettingsButton({ empty }: { empty: boolean }) {
  const { popup } = useTexts();
  return (
    <button type="button" class={empty ? "main-button" : "plain-button"} onClick={() => void openSettings(empty ? "new" : "")}>
      {empty ? popup.addSite : popup.settings}
    </button>
  );
}
