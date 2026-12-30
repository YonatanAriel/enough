import { useRef } from "preact/hooks";
import type { BlockedHours } from "../../../core/types";
import { clockOfMinute } from "../../../i18n/format";
import { bandParts, minuteAt, partOf } from "./band-position";

interface Props {
  hours: BlockedHours;
  dayStartMinute: number;
  onChange: (hours: BlockedHours) => void;
}

/** The same day line as everywhere else, with two handles to drag. The time fields below do the same from the keyboard. */
export function HoursBand({ hours, dayStartMinute, onChange }: Props) {
  const track = useRef<HTMLDivElement>(null);

  const drag = (edge: "startMinute" | "endMinute") => (event: PointerEvent) => {
    const handle = event.currentTarget as HTMLElement;
    if (event.type === "pointerdown") handle.setPointerCapture(event.pointerId);
    if (!track.current || !handle.hasPointerCapture(event.pointerId)) return;
    const { left, width } = track.current.getBoundingClientRect();
    const minute = minuteAt((event.clientX - left) / width, dayStartMinute);
    if (minute !== hours[edge]) onChange({ ...hours, [edge]: minute });
  };
  const handle = (edge: "startMinute" | "endMinute") => (
    <span
      class="hours-handle"
      style={{ left: `${partOf(hours[edge], dayStartMinute) * 100}%` }}
      onPointerDown={drag(edge)}
      onPointerMove={drag(edge)}
    />
  );
  return (
    <div class="day-band hours-band" dir="ltr" aria-hidden="true">
      <div class="day-band-track" ref={track}>
        {bandParts(hours, dayStartMinute).map(({ from, to }) => (
          <span key={from} class="day-band-blocked" style={{ left: `${from * 100}%`, width: `${(to - from) * 100}%` }} />
        ))}
      </div>
      {handle("startMinute")}
      {handle("endMinute")}
      {[0, 6, 12, 18].map((hour) => (
        <span key={hour} class="day-band-tick" style={{ left: `${partOf(hour * 60, dayStartMinute) * 100}%` }}>
          {clockOfMinute(hour * 60)}
        </span>
      ))}
    </div>
  );
}
