import type { Messages } from "../../../i18n";
import type { DraftProblem } from "./draft";

export function problemText(problem: DraftProblem, texts: Messages["editor"]["problems"]): string {
  return "text" in problem ? texts[problem.kind](problem.text) : texts[problem.kind];
}
