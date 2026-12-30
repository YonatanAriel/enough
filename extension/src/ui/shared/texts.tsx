import { createContext, type ComponentChildren } from "preact";
import { useContext, useLayoutEffect } from "preact/hooks";
import { messagesFor, type Messages } from "../../i18n";
import type { Language } from "../../storage/keys";
import { save } from "../../storage/store";

const Texts = createContext<Messages>(messagesFor("he"));

export const useTexts = () => useContext(Texts);

export function TextsProvider({ language, children }: { language: Language; children: ComponentChildren }) {
  const messages = messagesFor(language);
  useLayoutEffect(() => {
    document.documentElement.lang = language;
    document.documentElement.dir = messages.direction;
    document.title = messages.appName;
  }, [language]);
  return <Texts.Provider value={messages}>{children}</Texts.Provider>;
}

export function LanguageButton({ language }: { language: Language }) {
  const other = language === "he" ? "en" : "he";
  return (
    <button type="button" class="quiet-button" lang={other} onClick={() => void save({ language: other })}>
      {useTexts().otherLanguage}
    </button>
  );
}
