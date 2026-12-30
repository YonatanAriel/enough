import type { BlockedHours, Rule } from "../rules/ruleSet.ts";
import { quoted } from "../text/readableName.ts";
import type { Report, Source } from "./report.ts";

/** The rules as the owner set them, first as text and then in the shared format. */
export function rulesReport({ phone }: Source): Report {
  const { rules: ruleSet } = phone;
  if (ruleSet === undefined) return { text: "The phone hasn't sent any rules yet.", data: { rules: null } };

  const { rules, sections, paused, dayStartMinute } = ruleSet;
  const lines = [
    `Number of rules: ${rules.length}. A new day starts at ${clock(dayStartMinute)}.`,
    ...(paused ? ["All blocking is paused."] : []),
    ...rules.map(describeRule),
    ...(sections.length > 0 ? [`Switched off sections: ${sections.join(", ")}.`] : []),
  ];
  return { text: lines.join("\n"), data: { rules: ruleSet } };
}

function describeRule({ name, enabled, apps, sites, limit, blockedHours }: Rule): string {
  const parts = [
    [...apps, ...sites].map(quoted).join(", ") || "nothing",
    ...(limit === undefined ? [] : [describeLimit(limit)]),
    ...blockedHours.map(describeHours),
  ];
  return `- ${name === "" ? "Unnamed" : quoted(name)}${enabled ? "" : " (off)"}: ${parts.join("; ")}`;
}

function describeLimit({ minutes, byDay, shared }: NonNullable<Rule["limit"]>): string {
  const exceptions = Object.entries(byDay).map(([day, amount]) => `, ${day} ${amount}`);
  return `${minutes} min a day${exceptions.join("")}${shared ? " shared by all" : " each"}`;
}

function describeHours({ days, startMinute, endMinute }: BlockedHours): string {
  return `blocked ${clock(startMinute)}-${clock(endMinute)} on ${days.join(", ")}`;
}

function clock(minute: number): string {
  return `${String(Math.floor(minute / 60)).padStart(2, "0")}:${String(minute % 60).padStart(2, "0")}`;
}
