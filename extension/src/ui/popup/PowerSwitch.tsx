import { save } from "../../storage/store";
import { Switch } from "../shared/Switch";
import { useTexts } from "../shared/texts";

/** The extension's own off switch: one click, no questions, and it stays as the owner left it. */
export function PowerSwitch({ on }: { on: boolean }) {
  const { power } = useTexts();
  return (
    <section class={on ? "power" : "power power-off"}>
      <div class="power-row">
        <span class="power-text">{on ? power.on : power.off}</span>
        <Switch large on={on} label={power.on} onChange={(next) => void save({ on: next })} />
      </div>
      {!on && <p class="hint">{power.offHint}</p>}
    </section>
  );
}
