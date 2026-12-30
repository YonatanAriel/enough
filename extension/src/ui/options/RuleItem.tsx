import type { Facts } from "../../core/decide";
import type { PolicyRule } from "../../core/types";
import { ruleLine, ruleName } from "../shared/rule-text";
import { siteName } from "../../site-name/site-name";
import { Switch } from "../shared/Switch";
import { useTexts } from "../shared/texts";
import { switchRule } from "./edit-rules";

interface Props {
  rule: PolicyRule;
  facts: Facts;
  needsAccess: boolean;
  onEdit: () => void;
}

/** Rules from the phone are shown and not edited: this computer can only read them. */
export function RuleItem({ rule, facts, needsAccess, onEdit }: Props) {
  const messages = useTexts();
  const { rules: texts } = messages;
  const line = ruleLine(rule, facts, needsAccess, messages);
  const name = ruleName(rule);
  return (
    <li class="rule-item">
      <div class="rule-item-text">
        <bdi class="rule-name">{name}</bdi>
        {rule.name && <bdi class="rule-sites">{rule.sites.map(siteName).join(", ")}</bdi>}
        <span class={`rule-status tone-${line.tone}`}>{line.text}</span>
      </div>
      {rule.origin === "phone" ? (
        <span class="hint">{texts.fromPhone}</span>
      ) : (
        <>
          <button type="button" class="link-button" aria-label={`${texts.edit}: ${name}`} onClick={onEdit}>
            {texts.edit}
          </button>
          <Switch on={rule.enabled} label={texts.toggle(name)} onChange={(on) => void switchRule(rule.id, on)} />
        </>
      )}
    </li>
  );
}
