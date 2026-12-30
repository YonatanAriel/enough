import type { BlockedHours } from "../../../core/types";
import { MAX_HOURS } from "../../../core/validate";
import { Switch } from "../../shared/Switch";
import { useTexts } from "../../shared/texts";
import { newHours, type Draft } from "./draft";
import { HoursRow } from "./HoursRow";

interface Props {
  draft: Draft;
  edit: (part: Partial<Draft>) => void;
  dayStartMinute: number;
}

export function HoursField({ draft, edit, dayStartMinute }: Props) {
  const { editor } = useTexts();
  const { hours } = draft;
  const replace = (index: number, next: BlockedHours) => edit({ hours: hours.map((old, i) => (i === index ? next : old)) });
  return (
    <fieldset>
      <div class="setting">
        <span class="field-title">{editor.hours}</span>
        <Switch on={draft.hoursOn} label={editor.hours} onChange={(hoursOn) => edit({ hoursOn })} />
      </div>
      {draft.hoursOn && (
        <>
          {hours.map((row, index) => (
            <HoursRow
              key={index}
              hours={row}
              dayStartMinute={dayStartMinute}
              onChange={(next) => replace(index, next)}
              onRemove={hours.length > 1 ? () => edit({ hours: hours.filter((_, i) => i !== index) }) : null}
            />
          ))}
          {hours.length < MAX_HOURS && (
            <button type="button" class="link-button" onClick={() => edit({ hours: [...hours, newHours()] })}>
              {editor.addHours}
            </button>
          )}
        </>
      )}
    </fieldset>
  );
}
