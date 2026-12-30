import type { PhoneLink } from "../../../storage/keys";
import { pastText } from "../../../i18n/format";
import { ask } from "../../../messages";
import { useTexts } from "../../shared/texts";
import { disconnect } from "./connect";

export function Connected({ phone }: { phone: PhoneLink }) {
  const messages = useTexts();
  const { phone: texts } = messages;
  return (
    <div class="connected">
      <p>
        <bdi>{texts.connectedTo(new URL(phone.address).host)}</bdi>
      </p>
      {phone.checkedAt && <p class="hint">{texts.checkedAt(pastText(phone.checkedAt, Date.now(), messages))}</p>}
      {phone.rules?.paused && <p>{texts.paused}</p>}
      {phone.problem && (
        <p class="problem" role="alert">
          {texts.problems[phone.problem]}
        </p>
      )}
      <div class="actions">
        <button type="button" class="plain-button" onClick={() => void ask("sync")}>
          {texts.refresh}
        </button>
        <button type="button" class="link-button" onClick={() => void disconnect()}>
          {texts.disconnect}
        </button>
      </div>
    </div>
  );
}
