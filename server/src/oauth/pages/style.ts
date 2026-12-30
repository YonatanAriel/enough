import { Html } from "./html.ts";

export const STYLE = new Html(`
  :root {
    color-scheme: light dark;
    --ground: #e9eff0; --sheet: #fafcfc; --ink: #10262a; --quiet: #456066; --line: #b9c9cc;
    --action: #0e3a40; --on-action: #fafcfc; --notice: #6a2c5b;
  }
  @media (prefers-color-scheme: dark) {
    :root {
      --ground: #0a2226; --sheet: #123238; --ink: #dce8e8; --quiet: #a3babd; --line: #3b5c62;
      --action: #eda420; --on-action: #10262a; --notice: #e7b3da;
    }
  }
  * { box-sizing: border-box; }
  body {
    margin: 0; min-height: 100vh; display: grid; place-items: center; padding: 1rem;
    background: var(--ground); color: var(--ink);
    font: 1rem/1.55 "IBM Plex Sans Hebrew", system-ui, sans-serif;
  }
  main { width: 100%; max-width: 27rem; background: var(--sheet); border-radius: 1rem; padding: 1.75rem; }
  h1 { font-size: 1.5rem; line-height: 1.25; margin: 0 0 1.25rem; text-wrap: balance; }
  p { margin: 0 0 .75rem; }
  .goes-to { margin: 0; color: var(--quiet); }
  .host { display: block; font-size: 1.35rem; font-weight: 700; overflow-wrap: anywhere; margin-bottom: 1rem; }
  [dir="rtl"] .host { text-align: right; }
  .quiet { color: var(--quiet); font-size: .925rem; }
  #problem { margin: .75rem 0 0; }
  .notice { color: var(--notice); font-weight: 600; }
  label { display: block; font-weight: 600; margin-top: 1.25rem; }
  input {
    width: 100%; min-height: 3rem; margin: .35rem 0; padding: 0 .85rem; font: inherit; direction: ltr;
    color: var(--ink); background: var(--ground); border: 1px solid var(--quiet); border-radius: .6rem;
  }
  .actions { display: flex; flex-wrap: wrap; gap: .75rem; margin-top: 1.25rem; }
  button, .button {
    flex: 1 1 9rem; display: grid; place-items: center; min-height: 3rem; padding: 0 1rem; border-radius: .6rem;
    font: inherit; font-weight: 600; text-decoration: none; cursor: pointer;
    background: var(--action); color: var(--on-action); border: 1px solid var(--action);
  }
  .button.plain { background: transparent; color: var(--ink); border-color: var(--line); }
  :focus-visible { outline: 3px solid var(--notice); outline-offset: 2px; }
  .language { display: block; margin-top: 1.25rem; color: var(--quiet); font-size: .925rem; }
`);
