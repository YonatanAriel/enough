# Enough · די for Chrome

Blocks the sites you choose, at the hours and daily limits you choose. Works alone, or with the rules of the phone app
through your own server.

- **It sees only your sites.** It starts with access to nothing. Chrome asks you about each site when you add it, and
  hides every other address from the extension.
- **It has its own off switch.** One click in the toolbar popup. Off means nothing is blocked and nothing is counted.
- **Nothing is sent anywhere.** The only request is an optional read of your rules from your own server.
- Hebrew and English, light and dark.

## Install

See [INSTALL.md](INSTALL.md).

## Work on it

```bash
npm ci
npm run check         # types
npm test              # logic, and the whole extension against a stand-in Chrome
npm run build         # writes dist/, the folder that Chrome loads
npm run zip           # packs dist/ for another computer
npx playwright install chromium && npm run test:browser   # the same in a real Chrome
```

| Folder | What is in it |
|---|---|
| `src/core` | Rules, time and decisions. Plain functions that know nothing about Chrome |
| `src/background` | The service worker: blocks, counts, warns |
| `src/storage` | What is saved, and access to sites |
| `src/phone` | Reads the phone's rules from your server |
| `src/ui` | The popup, the settings page and the block page |
| `src/i18n` | Every text, in both languages |

## Permissions

| Permission | Why |
|---|---|
| `declarativeNetRequestWithHostAccess` | Hands Chrome the list of blocked sites, so a visit never starts loading |
| `storage` | Saves your rules and the time used, on this computer |
| `alarms` | Wakes the extension when hours begin or time runs out |
| `idle` | Stops counting when you leave the computer or lock it |
| `scripting` | Shows the one-minute note on the page, and asks it whether a video is playing |
| Access to a site | Asked for each site you add. Needed to see that it is open and to send it to the block page |

## Known limits

- Blocks visits to a site, not its videos or posts embedded in other sites.
- A blocked address stays in Chrome's history, as part of the block page's address.
- Private windows are covered only if you allow the extension there. A blocked site then shows a clean tab or Chrome's
  own page.
- A site can build a page inside the browser (`blob:` or `about:blank`). Chrome doesn't say whose it is, so it isn't
  blocked or counted.
- A video without sound counts as use for 15 minutes after the last touch. Later you count as away.
- If you allow private windows, the time used there on your listed sites is saved like any other, for up to two days.
- Time used on the phone and on this computer is not added together.
- Use is saved for up to two days. While Chrome is closed nothing can be deleted, so it goes the next time Chrome runs.
