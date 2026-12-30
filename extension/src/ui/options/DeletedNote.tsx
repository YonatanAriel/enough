import { useEffect } from "preact/hooks";
import type { Rule } from "../../core/types";
import { ruleName } from "../shared/rule-text";
import { useTexts } from "../shared/texts";
import { putRule, returnUnusedAccess } from "./edit-rules";

const SHOWN_MS = 8_000;

/** Undo instead of "are you sure?". Access to the sites is given back only when the note is gone. */
export function DeletedNote({ rule, onDone }: { rule: Rule; onDone: () => void }) {
  const { rules } = useTexts();
  useEffect(() => {
    const timer = setTimeout(() => {
      void returnUnusedAccess();
      onDone();
    }, SHOWN_MS);
    return () => clearTimeout(timer);
  }, [rule]);

  const undo = () => {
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
