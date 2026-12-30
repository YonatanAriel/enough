import type { SectionId } from "../core/types";
import type { SyncProblem } from "../storage/keys";

type With = (value: string) => string;

/** Every text the extension shows. A missing translation is a type error. */
export interface Messages {
  direction: "rtl" | "ltr";
  locale: string;
  otherLanguage: string;
  appName: string;
  shortDuration: (hours: number, minutes: number) => string;
  weekdays: string[];
  weekdaysShort: string[];
  dayAndTime: (day: string, time: string) => string;
  toolbar: Record<"on" | "off" | "needsAccess" | "failed" | "offBadge", string>;
  warning: Record<"limit" | "hours", With>;
  power: Record<"on" | "off" | "offHint", string>;
  status: Record<"off" | "alwaysBlocked" | "open" | "needsAccess", string> & Record<"blockedUntil" | "left" | "blocksAt", With>;
  popup: Record<"empty" | "addSite" | "settings" | "approve" | "phoneProblem", string> & { needsAccess: (count: number) => string };
  dayBand: string;
  blocked: Record<"opensAt" | "always" | "fromPhone" | "cleanTab" | "changeRule" | "nothing", string> &
    Record<"opensOn" | "byHours" | "byLimit" | "bySharedLimit" | "bySection" | "sectionHint" | "byRule" | "backTo" | "openNow" | "openSite", With>;
  sections: Record<"title" | "hint" | "fromPhone", string> & { names: Record<SectionId, string> };
  rules: Record<"title" | "empty" | "add" | "edit" | "fromPhone" | "undo" | "approve", string> & Record<"deleted" | "toggle", With>;
  editor: Record<
    | "newTitle" | "editTitle" | "sites" | "sitesHint" | "addSite" | "name" | "limit" | "minutesADay" | "otherDays" | "shared"
    | "separate" | "hours" | "from" | "to" | "addHours" | "removeHours" | "allDay" | "nextMorning" | "save" | "cancel" | "remove",
    string
  > & {
    removeSite: With;
    problems: Record<"invalid" | "tooBroad", With> & Record<"noSites" | "tooManySites" | "noTimes" | "noDays" | "badMinutes", string>;
  };
  settings: Record<
    | "title" | "dayStart" | "dayStartHint" | "dayStartFromPhone" | "warn" | "warnHint" | "privateWindows" | "privateOff"
    | "privateOn" | "openChromePage" | "sees" | "seesHint",
    string
  >;
  phone: Record<"title" | "hint" | "address" | "key" | "connect" | "connecting" | "disconnect" | "refresh" | "paused", string> &
    Record<"connectedTo" | "checkedAt", With> & { problems: Record<SyncProblem | "badAddress" | "noAccess", string> };
}
