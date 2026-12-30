import { SECTIONS } from "../../core/sections";
import type { RuleSet } from "../../core/types";
import { askAccess } from "../../storage/access";
import { Switch } from "../shared/Switch";
import { useTexts } from "../shared/texts";
import { returnUnusedAccess, switchSection } from "./edit-rules";

export function SectionList({ laptop, phone }: { laptop: RuleSet; phone: RuleSet | null }) {
  const { sections: texts } = useTexts();
  const onPhone = phone && !phone.paused ? phone.sections : [];
  return (
    <section>
      <h2>{texts.title}</h2>
      <p class="hint">{texts.hint}</p>
      <ul class="setting-list">
        {SECTIONS.map(({ id, site }) => {
          const toggle = async (on: boolean) => {
            // Chrome shows its question only straight after a click, so ask before anything that waits.
            const asked = on ? askAccess([site]) : Promise.resolve(true);
            await switchSection(id, on);
            await asked;
            if (!on) await returnUnusedAccess();
          };
          return (
            <li key={id} class="setting">
              <span>{texts.names[id]}</span>
              {onPhone.includes(id) ? (
                <span class="hint">{texts.fromPhone}</span>
              ) : (
                <Switch on={laptop.sections.includes(id)} label={texts.names[id]} onChange={(on) => void toggle(on)} />
              )}
            </li>
          );
        })}
      </ul>
    </section>
  );
}
