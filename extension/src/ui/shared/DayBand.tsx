import { dayBand } from "../../core/day-band";
import type { Facts } from "../../core/decide";
import { clockOfMinute } from "../../i18n/format";
import { useTexts } from "./texts";

const percent = (part: number) => `${part * 100}%`;

/** The owner's whole day in one line: blocked hours, use, and now. Time runs left to right in both languages. */
export function DayBand({ facts }: { facts: Facts }) {
  const band = dayBand(facts);
  return (
    <div class="day-band" dir="ltr" role="img" aria-label={useTexts().dayBand}>
      <div class="day-band-track">
        {band.blocked.map(({ from, to }) => (
          <span key={from} class="day-band-blocked" style={{ left: percent(from), width: percent(to - from) }} />
        ))}
        {band.used.map(({ from, width, level }) => (
          <span key={from} class="day-band-used" style={{ left: percent(from), width: percent(width), height: percent(level) }} />
        ))}
      </div>
      <span class="day-band-now" style={{ left: percent(band.now) }} />
      {band.ticks.map(({ at, minute }) => (
        <span key={at} class="day-band-tick" style={{ left: percent(at) }}>
          {clockOfMinute(minute)}
        </span>
      ))}
    </div>
  );
}
