import type { PhoneLink } from "../../../storage/keys";
import { useTexts } from "../../shared/texts";
import { ConnectForm } from "./ConnectForm";
import { Connected } from "./Connected";

export function PhoneSection({ phone }: { phone: PhoneLink | null }) {
  const { phone: texts } = useTexts();
  return (
    <section>
      <h2>{texts.title}</h2>
      <p class="hint">{texts.hint}</p>
      {phone ? <Connected phone={phone} /> : <ConnectForm />}
    </section>
  );
}
