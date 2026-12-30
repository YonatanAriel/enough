import { useState } from "preact/hooks";
import type { Rule } from "../../../core/types";
import { askAccess } from "../../../storage/access";
import { useTexts } from "../../shared/texts";
import { putRule, returnUnusedAccess } from "../edit-rules";
import { draftOf, ruleOf, type Draft, type DraftProblem } from "./draft";
import { HoursField } from "./HoursField";
import { LimitField } from "./LimitField";
import { problemText } from "./problem-text";
import { SitesField } from "./SitesField";

interface Props {
  rule: Rule | null;
  dayStartMinute: number;
  onClose: () => void;
  onDelete: (rule: Rule) => void;
}

export function RuleEditor({ rule, dayStartMinute, onClose, onDelete }: Props) {
  const { editor } = useTexts();
  const [draft, setDraft] = useState(() => draftOf(rule));
  const [problem, setProblem] = useState<DraftProblem | null>(null);

  const edit = (part: Partial<Draft>) => {
    setDraft((current) => ({ ...current, ...part }));
    setProblem(null);
  };
  const submit = async (event: Event) => {
    event.preventDefault();
    const result = ruleOf(draft);
    if ("problem" in result) return setProblem(result.problem);
    // Chrome shows its question only straight after a click, so ask before anything that waits.
    const asked = askAccess(result.rule.sites);
    await putRule(result.rule);
    await asked;
    await returnUnusedAccess();
    onClose();
  };
  return (
    <form class="editor" onSubmit={(event) => void submit(event)}>
      <h1>{rule ? editor.editTitle : editor.newTitle}</h1>
      <SitesField draft={draft} edit={edit} onProblem={setProblem} />
      <LimitField draft={draft} edit={edit} />
      <HoursField draft={draft} edit={edit} dayStartMinute={dayStartMinute} />
      <label class="field">
        <span>{editor.name}</span>
        <input type="text" maxLength={60} value={draft.name} onInput={(event) => edit({ name: event.currentTarget.value })} />
      </label>
      {problem && (
        <p class="problem" role="alert">
          {problemText(problem, editor.problems)}
        </p>
      )}
      <div class="actions">
        <button type="submit" class="main-button">
          {editor.save}
        </button>
        <button type="button" class="plain-button" onClick={onClose}>
          {editor.cancel}
        </button>
        {rule && (
          <button type="button" class="link-button" onClick={() => onDelete(rule)}>
            {editor.remove}
          </button>
        )}
      </div>
    </form>
  );
}
