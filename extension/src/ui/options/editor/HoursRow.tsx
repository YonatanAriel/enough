import { WEEKDAYS, type BlockedHours, type Weekday } from "../../../core/types";
import { ClockInput } from "../../shared/ClockInput";
import { useTexts } from "../../shared/texts";
import { HoursBand } from "./HoursBand";

interface Props {
  hours: BlockedHours;
  dayStartMinute: number;
  onChange: (hours: BlockedHours) => void;
  onRemove: (() => void) | null;
}

export function HoursRow({ hours, dayStartMinute, onChange, onRemove }: Props) {
  const { editor, weekdays, weekdaysShort } = useTexts();
  const { days, startMinute, endMinute } = hours;
  const toggle = (day: Weekday) =>
    onChange({ ...hours, days: WEEKDAYS.filter((other) => (other === day ? !days.includes(day) : days.includes(other))) });
  return (
    <div class="hours-row">
      <div class="days">
        {WEEKDAYS.map((day, index) => (
          <button key={day} type="button" aria-pressed={days.includes(day)} aria-label={weekdays[index]!} onClick={() => toggle(day)}>
            {weekdaysShort[index]}
          </button>
        ))}
      </div>
      <HoursBand hours={hours} dayStartMinute={dayStartMinute} onChange={onChange} />
      <div class="hours-times">
        <ClockInput label={editor.from} minute={startMinute} onChange={(minute) => onChange({ ...hours, startMinute: minute })} />
        <ClockInput label={editor.to} minute={endMinute} onChange={(minute) => onChange({ ...hours, endMinute: minute })} />
        <span class="hint">{endMinute === startMinute ? editor.allDay : endMinute < startMinute ? editor.nextMorning : ""}</span>
        {onRemove && (
          <button type="button" class="link-button" onClick={onRemove}>
            {editor.removeHours}
          </button>
        )}
      </div>
    </div>
  );
}
