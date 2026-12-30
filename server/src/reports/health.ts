import type { GuardState } from "../sync/sync.ts";
import type { Report, Source } from "./report.ts";

const MEANING: Record<GuardState, string> = {
  RUNNING: "Blocking is on.",
  PAUSED: "Blocking was turned off inside the app.",
  OFF_BY_OWNER: "Blocking was turned off in Android's settings by the owner.",
  NOT_SET_UP: "Blocking hasn't been set up yet.",
  STOPPED: "Blocking should be running, but it stopped.",
};

/** Whether blocking works, as far as the phone's last sync tells. */
export function healthReport({ phone, days, now }: Source): Report {
  const { health, syncedAt } = phone;
  const minutesSinceSync = Math.max(0, Math.floor((now - syncedAt) / 60));
  return {
    text:
      `${health === undefined ? "The phone hasn't said how blocking is doing." : MEANING[health.guard]} ` +
      `The phone last synced ${minutesSinceSync} minutes ago; what happened since then isn't known here.`,
    data: {
      guard: health?.guard ?? null,
      guardLastSeen: health === undefined ? null : days.zone.toIso(health.lastSeen),
      minutesSinceSync,
    },
  };
}
