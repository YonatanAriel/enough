import type { SyncProblem } from "../../storage/keys";
import { openSettings } from "../shared/links";
import { useTexts } from "../shared/texts";

export function Notices({ missing, phoneProblem }: { missing: string[]; phoneProblem: SyncProblem | null }) {
  const { popup } = useTexts();
  return (
    <>
      {missing.length > 0 && (
        <div class="notice" role="status">
          <p>{popup.needsAccess(missing.length)}</p>
          {/* Chrome's question closes this small window, so it is asked on the settings page. */}
          <button type="button" class="plain-button" onClick={() => void openSettings()}>
            {popup.approve}
          </button>
        </div>
      )}
      {phoneProblem && (
        <div class="notice" role="status">
          <p>{popup.phoneProblem}</p>
        </div>
      )}
    </>
  );
}
