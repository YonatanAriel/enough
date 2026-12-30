import { useState } from "preact/hooks";
import { joinPolicy } from "../../core/policy";
import type { Rule } from "../../core/types";
import { LanguageButton, TextsProvider, useTexts } from "../shared/texts";
import { useNow, useSaved } from "../shared/use-saved";
import { DeletedNote } from "./DeletedNote";
import { deleteRule } from "./edit-rules";
import { Lists } from "./Lists";
import { RuleEditor } from "./editor/RuleEditor";
import { usePlace } from "./use-place";

export function Options() {
  const saved = useSaved("language", "laptopRules", "phone", "usage", "warn");
  const now = useNow(15_000);
  const [place, go] = usePlace();
  const [deleted, setDeleted] = useState<Rule | null>(null);
  if (!saved) return null;

  const facts = { policy: joinPolicy(saved.laptopRules, saved.phone?.rules ?? null), usage: saved.usage, now };
  const rule = place.kind === "rule" ? saved.laptopRules.rules.find(({ id }) => id === place.id) : undefined;
  const editing: Rule | "new" | null = place.kind === "new" ? "new" : (rule ?? null);
  return (
    <TextsProvider language={saved.language}>
      <header class="options-head">
        <Brand />
        <LanguageButton language={saved.language} />
      </header>
      <main class="options">
        {editing ? (
          <RuleEditor
            key={editing === "new" ? "new" : editing.id}
            rule={editing === "new" ? null : editing}
            dayStartMinute={facts.policy.dayStartMinute}
            onClose={() => go("")}
            onDelete={(gone) => {
              setDeleted(gone);
              go("");
              void deleteRule(gone.id);
            }}
          />
        ) : (
          <Lists saved={saved} facts={facts} onEdit={(id) => go(id ? `rule/${id}` : "new")} />
        )}
        {deleted && <DeletedNote rule={deleted} onDone={() => setDeleted(null)} />}
      </main>
    </TextsProvider>
  );
}

const Brand = () => <span class="brand">{useTexts().appName}</span>;
