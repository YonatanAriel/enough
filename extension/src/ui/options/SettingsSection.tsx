import type { RuleSet } from "../../core/types";
import { clockOfMinute } from "../../i18n/format";
import { save } from "../../storage/store";
import { ClockInput } from "../shared/ClockInput";
import { Switch } from "../shared/Switch";
import { useTexts } from "../shared/texts";
import { setDayStart } from "./edit-rules";
import { PrivateWindows } from "./PrivateWindows";

interface Props {
  laptop: RuleSet;
  phoneDayStart: number | null;
  warn: boolean;
}

export function SettingsSection({ laptop, phoneDayStart, warn }: Props) {
  const { settings } = useTexts();
  return (
    <section>
      <h2>{settings.title}</h2>
      <ul class="setting-list">
        <li class="setting">
          <div>
            <span>{settings.dayStart}</span>
            <p class="hint">{phoneDayStart === null ? settings.dayStartHint : settings.dayStartFromPhone}</p>
          </div>
          {phoneDayStart === null ? (
            <ClockInput label={settings.dayStart} minute={laptop.dayStartMinute} onChange={(minute) => void setDayStart(toQuarter(minute))} />
          ) : (
            <bdi class="setting-value">{clockOfMinute(phoneDayStart)}</bdi>
          )}
        </li>
        <li class="setting">
          <div>
            <span>{settings.warn}</span>
            <p class="hint">{settings.warnHint}</p>
          </div>
          <Switch on={warn} label={settings.warn} onChange={(on) => void save({ warn: on })} />
        </li>
        <PrivateWindows />
        <li class="setting">
          <div>
            <span>{settings.sees}</span>
            <p class="hint">{settings.seesHint}</p>
          </div>
        </li>
      </ul>
    </section>
  );
}

/** Use is counted in quarter hours, so a day has to start on one. */
const toQuarter = (minute: number) => Math.floor(minute / 15) * 15;
