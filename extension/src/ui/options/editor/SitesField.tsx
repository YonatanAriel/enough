import { siteName } from "../../../site-name/site-name";
import { useTexts } from "../../shared/texts";
import { addPending, type Draft, type DraftProblem } from "./draft";

interface Props {
  draft: Draft;
  edit: (part: Partial<Draft>) => void;
  onProblem: (problem: DraftProblem) => void;
}

export function SitesField({ draft, edit, onProblem }: Props) {
  const { editor } = useTexts();
  const add = () => {
    const result = addPending(draft);
    if ("problem" in result) onProblem(result.problem);
    else edit(result);
  };
  return (
    <fieldset>
      <label class="field" for="site">
        {editor.sites}
      </label>
      <p class="hint" id="site-hint">
        {editor.sitesHint}
      </p>
      {draft.sites.length > 0 && (
        <ul class="site-chips">
          {draft.sites.map((site) => (
            <li key={site}>
              <bdi>{siteName(site)}</bdi>
              <button
                type="button"
                aria-label={editor.removeSite(siteName(site))}
                onClick={() => edit({ sites: draft.sites.filter((other) => other !== site) })}
              >
                ×
              </button>
            </li>
          ))}
        </ul>
      )}
      <div class="site-add">
        <input
          id="site"
          dir="ltr"
          type="text"
          autofocus={draft.sites.length === 0}
          autocapitalize="none"
          autocomplete="off"
          spellcheck={false}
          placeholder="example.com"
          aria-describedby="site-hint"
          value={draft.pending}
          onInput={(event) => edit({ pending: event.currentTarget.value })}
          onKeyDown={(event) => {
            if (event.key !== "Enter" || !draft.pending.trim()) return;
            event.preventDefault();
            add();
          }}
        />
        <button type="button" class="plain-button" onClick={add}>
          {editor.addSite}
        </button>
      </div>
    </fieldset>
  );
}
