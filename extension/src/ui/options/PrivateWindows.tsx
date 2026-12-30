import { useEffect, useState } from "preact/hooks";
import { useTexts } from "../shared/texts";

/** Only the owner can let an extension into private windows, on Chrome's own page. */
export function PrivateWindows() {
  const { settings } = useTexts();
  const [allowed, setAllowed] = useState<boolean | null>(null);
  useEffect(() => {
    void chrome.extension.isAllowedIncognitoAccess().then(setAllowed);
  }, []);
  if (allowed === null) return null;
  return (
    <li class="setting">
      <div>
        <span>{settings.privateWindows}</span>
        <p class="hint">{allowed ? settings.privateOn : settings.privateOff}</p>
      </div>
      {!allowed && (
        <button type="button" class="link-button" onClick={() => void openChromePage()}>
          {settings.openChromePage}
        </button>
      )}
    </li>
  );
}

async function openChromePage(): Promise<void> {
  await chrome.tabs.create({ url: `chrome://extensions/?id=${chrome.runtime.id}` });
}
