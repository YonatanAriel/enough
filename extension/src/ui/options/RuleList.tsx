import type { Facts } from "../../core/decide";
import { askAccess, sitesOf } from "../../storage/access";
import { useTexts } from "../shared/texts";
import { useMissingAccess } from "../shared/use-access";
import { RuleItem } from "./RuleItem";

interface Props {
  facts: Facts;
  onEdit: (id: string | null) => void;
}

export function RuleList({ facts, onEdit }: Props) {
  const { rules: texts, popup } = useTexts();
  const { rules } = facts.policy;
  const missing = useMissingAccess(sitesOf(facts.policy));
  return (
    <section>
      <div class="section-head">
        <h1>{texts.title}</h1>
        <button type="button" class="main-button" onClick={() => onEdit(null)}>
          {texts.add}
        </button>
      </div>
      {missing.length > 0 && (
        <div class="notice" role="status">
          <p>{popup.needsAccess(missing.length)}</p>
          <button type="button" class="plain-button" onClick={() => void askAccess(missing)}>
            {texts.approve}
          </button>
        </div>
      )}
      {rules.length === 0 && <p class="hint">{texts.empty}</p>}
      <ul class="rule-list">
        {rules.map((rule) => (
          <RuleItem
            key={`${rule.origin}-${rule.id}`}
            rule={rule}
            facts={facts}
            needsAccess={rule.sites.some((site) => missing.includes(site))}
            onEdit={() => onEdit(rule.id)}
          />
        ))}
      </ul>
    </section>
  );
}
