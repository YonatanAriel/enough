import { isLoopback } from "../../http/loopback.ts";
import type { Client } from "../client.ts";
import { html, type Html } from "./html.ts";
import { pageResponse } from "./layout.ts";
import { WORDS, type Language } from "./words.ts";

export type SignInProblem = "wrongKey" | "tooManyTries";

interface SignIn {
  language: Language;
  params: Map<string, string>;
  client: Client;
  redirectUri: string;
  cancelAddress: string;
  problem: SignInProblem | undefined;
  status: number;
}

const CARRIED = [
  "client_id",
  "redirect_uri",
  "response_type",
  "code_challenge",
  "code_challenge_method",
  "resource",
  "state",
];

/** Shows first where the answer goes, because that is the only thing an app can't make up. */
export function signInPage({
  language,
  params,
  client,
  redirectUri,
  cancelAddress,
  problem,
  status,
}: SignIn): Response {
  const words = WORDS[language];
  const target = new URL(redirectUri);
  const [beforeName, afterName] = words.callsItself;
  const carried = CARRIED.flatMap((name) => hidden(name, params.get(name)));
  const content = html` <p class="goes-to">${words.goesTo}</p>
    <bdi class="host" dir="ltr">${target.host}</bdi>
    ${isLoopback(target) ? html`<p class="notice">${words.ownComputer}</p>` : ""}
    ${client.name === "" ? "" : html`<p class="quiet">${beforeName}<bdi>${client.name}</bdi>${afterName}</p>`}
    <p>${words.canRead} ${words.cantChange}</p>
    <p><strong>${words.onlyIfYou}</strong> ${words.neverFromLink}</p>
    <form method="post" action="/oauth/authorize" autocomplete="off">
      ${carried}${hidden("ui_locales", language)}
      <label for="owner-key">${words.ownerKey}</label>
      <input
        id="owner-key"
        name="owner_key"
        type="password"
        required
        maxlength="100"
        autocomplete="current-password"
        aria-describedby="owner-key-hint${problem ? " problem" : ""}"
      />
      <span id="owner-key-hint" class="quiet">${words.ownerKeyHint}</span>
      ${problem === undefined ? "" : html`<p id="problem" class="notice" role="alert">${words[problem]}</p>`}
      <div class="actions">
        <button type="submit">${words.allow}</button>
        <a class="button plain" href="${cancelAddress}">${words.cancel}</a>
      </div>
    </form>
    ${languageLink(language, params)}`;
  // Without its own origin in the form, the browser would send "null", and the check for foreign forms needs it.
  return pageResponse({ language, title: words.title, content, status, referrerPolicy: "same-origin" });
}

/**
 * Sends the browser on with a page instead of a redirect: a redirect after a form counts as part of the form, and
 * `form-action 'self'` would stop it.
 */
export function donePage(language: Language, address: string): Response {
  const words = WORDS[language];
  const content = html`<p>${words.done}</p>
    <a class="button" href="${address}">${words.goOn}</a>`;
  const head = html`<meta http-equiv="refresh" content="0;url=${address}" />`;
  return pageResponse({ language, title: words.doneTitle, content, head, status: 200 });
}

export function problemPage(language: Language): Response {
  const words = WORDS[language];
  return pageResponse({ language, title: words.problemTitle, content: html`<p>${words.problem}</p>`, status: 400 });
}

function hidden(name: string, value: string | undefined): Html[] {
  return value === undefined ? [] : [html`<input type="hidden" name="${name}" value="${value}" />`];
}

function languageLink(language: Language, params: Map<string, string>): Html {
  const [other, name] = language === "he" ? ["en", "English"] : ["he", "עברית"];
  const carried = CARRIED.flatMap((key) => (params.has(key) ? [[key, params.get(key) ?? ""]] : []));
  const query = new URLSearchParams([...carried, ["ui_locales", other]]);
  return html`<a class="language" lang="${other}" href="/oauth/authorize?${query.toString()}">${name}</a>`;
}
