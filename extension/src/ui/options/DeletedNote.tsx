import { useEffect } from "preact/hooks";
import type { Rule } from "../../core/types";
import { ask } from "../../messages";
import { askAccess } from "../../storage/access";
import { ruleName } from "../shared/rule-text";
import { useTexts } from "../shared/texts";
import { putRule } from "./edit-rules";

const SHOWN_MS = 8_000;

/** Undo instead of "are you sure?". Access to the sites is given back a minute later. */
export function DeletedNote({ rule, onDone }: { rule: Rule; onDone: () => void }) {
  const { rules } = useTexts();
  useEffect(() => {
    void ask("returnUnusedAccessSoon");
    const timer = setTimeout(onDone, SHOWN_MS);
    return () => clearTimeout(timer);
  }, [rule]);

  const undo = () => {
    // Access may have been given back already. Chrome doesn't ask again for what it allowed before.
    void askAccess(rule.sites);
    void putRule(rule);
    onDone();
  };
  return (
    <div class="deleted-note" role="status">
      <span>{rules.deleted(ruleName(rule))}</span>
      <button type="button" class="link-button" onClick={undo}>
        {rules.undo}
      </button>
    </div>
  );
}
