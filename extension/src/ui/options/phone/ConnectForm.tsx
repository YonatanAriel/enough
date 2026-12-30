import { useState } from "preact/hooks";
import { useTexts } from "../../shared/texts";
import { connect, type ConnectProblem } from "./connect";

export function ConnectForm() {
  const { phone } = useTexts();
  const [address, setAddress] = useState("");
  const [key, setKey] = useState("");
  const [busy, setBusy] = useState(false);
  const [problem, setProblem] = useState<ConnectProblem | null>(null);

  const submit = async (event: Event) => {
    event.preventDefault();
    setBusy(true);
    setProblem(await connect(address, key));
    setBusy(false);
  };
  return (
    <form class="connect" onSubmit={(event) => void submit(event)}>
      <label class="field">
        <span>{phone.address}</span>
        <input dir="ltr" type="text" required placeholder="https://" spellcheck={false} value={address} onInput={(event) => setAddress(event.currentTarget.value)} />
      </label>
      <label class="field">
        <span>{phone.key}</span>
        <input dir="ltr" type="password" required autocomplete="off" value={key} onInput={(event) => setKey(event.currentTarget.value)} />
      </label>
      <button type="submit" class="plain-button" disabled={busy}>
        {busy ? phone.connecting : phone.connect}
      </button>
      {problem && (
        <p class="problem" role="alert">
          {phone.problems[problem]}
        </p>
      )}
    </form>
  );
}
