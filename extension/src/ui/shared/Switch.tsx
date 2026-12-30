interface Props {
  on: boolean;
  label: string;
  onChange: (on: boolean) => void;
  large?: boolean;
}

/** A switch whose name is read aloud. Put visible text beside it. */
export function Switch({ on, label, onChange, large }: Props) {
  return (
    <button
      type="button"
      role="switch"
      class={large ? "switch switch-large" : "switch"}
      aria-checked={on}
      aria-label={label}
      onClick={() => onChange(!on)}
    >
      <span class="switch-knob" />
    </button>
  );
}
