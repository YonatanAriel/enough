import { randomToken } from "../../crypto/randomToken.ts";
import { html, type Html } from "./html.ts";
import { STYLE } from "./style.ts";
import type { Language } from "./words.ts";

interface Page {
  language: Language;
  title: string;
  content: Html;
  head?: Html;
  status: number;
  referrerPolicy?: "no-referrer" | "same-origin";
}

/** Wraps a page. Nothing may be loaded, framed or run; the form can only be sent back here. */
export function pageResponse({ language, title, content, head, status, referrerPolicy }: Page): Response {
  const nonce = randomToken();
  const page = html`<!doctype html>
    <html lang="${language}" dir="${language === "he" ? "rtl" : "ltr"}">
      <head>
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1" />
        <title>${title}</title>
        ${head ?? ""}
        <style nonce="${nonce}">
          ${STYLE}
        </style>
      </head>
      <body>
        <main>
          <h1>${title}</h1>
          ${content}
        </main>
      </body>
    </html>`;
  return new Response(page.text, {
    status,
    headers: {
      "Content-Type": "text/html; charset=utf-8",
      "Content-Language": language,
      "Content-Security-Policy": `default-src 'none'; style-src 'nonce-${nonce}'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'`,
      "Referrer-Policy": referrerPolicy ?? "no-referrer",
    },
  });
}
