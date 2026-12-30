import type { Facts } from "../../core/decide";
import { ruleStatus } from "../../core/status";
import type { PolicyRule, Rule } from "../../core/types";
import type { Messages } from "../../i18n";
import { durationText, momentText } from "../../i18n/format";
import { siteName } from "../../site-name/site-name";

export interface RuleLine {
  text: string;
  tone: "quiet" | "left" | "blocked" | "attention";
}

export function ruleLine(rule: PolicyRule, facts: Facts, needsAccess: boolean, messages: Messages): RuleLine {
  const status = ruleStatus(rule, facts);
  const { status: texts } = messages;
  if (status.state === "off") return { text: texts.off, tone: "quiet" };
  if (needsAccess) return { text: texts.needsAccess, tone: "attention" };
  if (status.state === "blocked") {
    const text = status.until === null ? texts.alwaysBlocked : texts.blockedUntil(momentText(status.until, facts.now, messages));
    return { text, tone: "blocked" };
  }
  if (status.secondsLeft !== null) return { text: texts.left(durationText(status.secondsLeft, messages)), tone: "left" };
  if (status.closesAt !== null) return { text: texts.blocksAt(momentText(status.closesAt, facts.now, messages)), tone: "quiet" };
  return { text: texts.open, tone: "quiet" };
}

/** The owner's own name for the rule, or its sites when they gave none. */
export const ruleName = (rule: Rule): string => rule.name || rule.sites.map(siteName).join(", ");
