import { WEEKDAYS } from "../../../core/types";
import { Switch } from "../../shared/Switch";
import { useTexts } from "../../shared/texts";
import type { Draft } from "./draft";

export function LimitField({ draft, edit }: { draft: Draft; edit: (part: Partial<Draft>) => void }) {
  const { editor, weekdays } = useTexts();
  return (
    <fieldset>
      <div class="setting">
        <span class="field-title">{editor.limit}</span>
        <Switch on={draft.limitOn} label={editor.limit} onChange={(limitOn) => edit({ limitOn })} />
      </div>
      {draft.limitOn && (
        <>
          <label class="minutes">
            <input inputMode="numeric" maxLength={4} value={draft.minutes} onInput={(event) => edit({ minutes: event.currentTarget.value })} />
            <span>{editor.minutesADay}</span>
          </label>
          {draft.sites.length > 1 && <SharedChoice draft={draft} edit={edit} />}
          <div class="setting">
            <span>{editor.otherDays}</span>
            <Switch on={draft.byDayOn} label={editor.otherDays} onChange={(byDayOn) => edit({ byDayOn })} />
          </div>
          {draft.byDayOn && (
            <div class="by-day">
              {WEEKDAYS.map((day, index) => (
                <label key={day} class="field">
                  <span>{weekdays[index]}</span>
                  <input
                    inputMode="numeric"
                    maxLength={4}
                    placeholder={draft.minutes}
                    value={draft.byDay[day] ?? ""}
                    onInput={(event) => edit({ byDay: { ...draft.byDay, [day]: event.currentTarget.value } })}
                  />
                </label>
              ))}
            </div>
          )}
        </>
      )}
    </fieldset>
  );
}

function SharedChoice({ draft, edit }: { draft: Draft; edit: (part: Partial<Draft>) => void }) {
  const { editor } = useTexts();
  return (
    <div class="choice" role="radiogroup" aria-label={editor.limit}>
      {[true, false].map((shared) => (
        <label key={String(shared)}>
          <input type="radio" name="shared" checked={draft.shared === shared} onChange={() => edit({ shared })} />
          <span>{shared ? editor.shared : editor.separate}</span>
        </label>
      ))}
    </div>
  );
}
