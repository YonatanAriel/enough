import { useEffect, useState } from "preact/hooks";
import { clockOfMinute, readClock } from "../../i18n/format";

interface Props {
  minute: number;
  label: string;
  onChange: (minute: number) => void;
}

/** A 24-hour time that can be typed as "7", "730" or "7:30". Chrome's own field follows the computer's region instead. */
export function ClockInput({ minute, label, onChange }: Props) {
  const [text, setText] = useState(clockOfMinute(minute));
  useEffect(() => setText(clockOfMinute(minute)), [minute]);

  const finish = () => {
    const typed = readClock(text);
    setText(clockOfMinute(typed ?? minute));
    if (typed !== null && typed !== minute) onChange(typed);
  };
  return (
    <label class="field clock-field">
      <span>{label}</span>
      <input
        dir="ltr"
        inputMode="numeric"
        maxLength={5}
        value={text}
        onInput={(event) => setText(event.currentTarget.value)}
        onFocus={(event) => event.currentTarget.select()}
        onBlur={finish}
        onKeyDown={(event) => event.key === "Enter" && event.currentTarget.blur()}
      />
    </label>
  );
}
