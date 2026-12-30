import type { Facts } from "../../core/decide";
import { ruleLine, ruleName } from "../shared/rule-text";
import { useTexts } from "../shared/texts";

export function RuleRows({ facts, missing }: { facts: Facts; missing: string[] }) {
  const messages = useTexts();
  const { rules } = facts.policy;
  if (rules.length === 0) return <p class="hint">{messages.popup.empty}</p>;
  return (
    <ul class="rule-rows">
      {rules.map((rule) => {
        const line = ruleLine(rule, facts, rule.sites.some((site) => missing.includes(site)), messages);
        return (
          <li key={`${rule.origin}-${rule.id}`}>
            <bdi class="rule-name">{ruleName(rule)}</bdi>
            <span class={`rule-status tone-${line.tone}`}>{line.text}</span>
          </li>
        );
      })}
    </ul>
  );
}
