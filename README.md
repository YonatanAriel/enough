# Enough · די

[![Android](https://github.com/YonatanAriel/enough/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/YonatanAriel/enough/actions/workflows/android.yml)
[![Server](https://github.com/YonatanAriel/enough/actions/workflows/server.yml/badge.svg?branch=main)](https://github.com/YonatanAriel/enough/actions/workflows/server.yml)

**A screen-time blocker for Android that keeps the promises you make to yourself.**

Set a daily limit or blocked hours for any app or website, or switch off only the endless part: Reels, Stories, Shorts.
When your own rule says stop, Enough closes it. Offline, private, open source, in Hebrew and English.

| | | |
|---|---|---|
| ![Home: the day so far and the time left for each rule](docs/screens/home.png) | ![Rules and the switches for parts of apps](docs/screens/rules.png) | ![The rule editor](docs/screens/rule-editor.png) |
| ![Typing a text before a rule allows more](docs/screens/typing.png) | ![Insights: weeks, hours and apps](docs/screens/insights.png) | ![Home in Hebrew, dark](docs/screens/home-hebrew-dark.png) |

*Made-up data.*

## Built to be fast, small and provable

| What it promises | How | The proof |
|---|---|---|
| **It closes what your rule covers** | It reacts to Android's own window events and sets one timer. Nothing polls in a loop | [200 quick openings in a row](.github/scripts/tests/40-two-hundred-openings.sh), on Android 13, 14 and 16 emulators. The run fails if one stays in front for more than 1.5 seconds. Most are gone in 0.2 |
| **A weak moment can't loosen a rule** | Stricter is instant, looser needs typing. The app works out which one a change is | [20,000 random rule edits](core/src/test/kotlin/enough/core/decide/TighteningNeverOpensTest.kt), and no free one ever opens anything |
| **It stays small** | The blocker runs in a process of its own, with no UI framework and no network code in its path | The emulator run [fails above 60 MB](.github/scripts/tests/80-memory.sh) of memory. It uses 30 to 40 |
| **It comes back** | Android starts it again after a kill or a reboot, and a watchdog job checks every 15 minutes | Tests that [kill it](.github/scripts/tests/85-killed.sh) and [restart the device](.github/scripts/tests/90-reboot.sh) |
| **Your data stays yours** | No account, ads, trackers or crash reports. Without a server of your own, nothing is sent | [PRIVACY.md](PRIVACY.md) lists everything it reads, keeps and sends |

More than 700 unit tests and 16 end-to-end emulator tests run on GitHub, with websites in real Chrome, split screen,
floating videos, calls and restarts. Reels and Stories are tested with [stand-in apps](testing/README.md).

## Under the hood

```mermaid
flowchart LR
  event([A window changed]) --> see[See which apps<br/>are visible]
  see --> look[Read the address bar<br/>or find the Reel]
  look --> decide{Decide,<br/>from memory}
  decide -- allowed --> timer[One timer for the<br/>next change]
  decide -- blocked --> close[Show the message,<br/>leave the app]
```

- **The rules engine knows nothing about Android.** [`core/`](core) is plain Kotlin, so every decision can be tested on
  any computer in seconds.
- **Time can't be won back.** Usage is stored in quarter hours since 1970. Any time zone, clock change or start of day
  is then a plain sum ([`Bucket`](core/src/main/kotlin/enough/core/usage/Bucket.kt)).
- **It knows a Reel from a chat.** The one a friend sent you opens. Swiping on to the next one doesn't
  ([`SectionWatch`](core/src/main/kotlin/enough/core/screen/section/SectionWatch.kt)).
- **The server has no runtime dependencies.** Sign-in (OAuth 2.1 with PKCE), sync and the MCP endpoint for AI assistants
  are written in small TypeScript files on Cloudflare Workers and D1 ([`server/`](server)).
- **Small files, one job each.** About 380 source files, 45 lines long on average.

The whole story, with diagrams: [docs/architecture.md](docs/architecture.md).

## What it does

- **Daily limits** in minutes, different on some weekdays if you like, shared by several apps and sites or for each one.
- **Blocked hours**, also overnight or all day.
- **Parts of apps**: Instagram Reels and Stories, Facebook Reels and Stories, YouTube Shorts. The rest of the app stays
  open. A Reel that someone sent you opens; swiping on to the next one doesn't.
- **An app and its website share one limit**, in every [browser it can
  read](core/src/main/kotlin/enough/core/web/Browsers.kt).
- **Stricter is instant, looser takes typing.** Allowing more needs a text of 30, 60 or 100 random letters. Then the
  change works right away.
- **Your day starts when you say.** Moving the start can't win back time.
- **Insights**, a home screen widget, a warning one minute before, and a backup file.

## What it deliberately doesn't do

- **No lock-in.** You can always switch it off in Android's settings or uninstall it, and it stays off. It never guards
  the settings against you.
- **No trackers, ads, account or crash reports.** Without a server of your own, the app connects to nothing.
  [PRIVACY.md](PRIVACY.md) lists everything it reads and keeps.
- **No waiting screens, streaks or guilt.** The cover names the rule, says when it opens again, and leaves.
- **It never closes** calls, the emergency dialer, alarms, settings, keyboards or the home screen.

## Build

You need a JDK (17 or newer) and the Android SDK with platform 37.1.

```sh
./gradlew :app:assembleDebug            # app/build/outputs/apk/debug/
./gradlew -PcoreOnly :core:test         # only the rules engine: needs a JDK, no Android SDK
```

`:app:assembleRelease` makes an unsigned APK. [docs/releasing.md](docs/releasing.md) explains how releases are signed.

## Install and set up

Android 13 or newer.

1. Get an APK: build it as above, or sign in to GitHub and take `enough-trial` from the newest green
   [Android run on `main`](https://github.com/YonatanAriel/enough/actions/workflows/android.yml?query=branch%3Amain).
   Open it on the phone and allow the installation.
2. Open Enough. It asks for one permission at a time and shows the path on your kind of phone.
3. The first tap on the accessibility switch may be refused, because the app didn't come from a
   store. That is expected: allow restricted settings on the app's info page and try again. The setup leads through it.
4. On Xiaomi, Redmi and POCO phones also allow background autostart and remove the battery restriction, or the phone may
   stop the app. Allow opening new windows from the background too, or blocked websites get no clean tab.
5. Add a rule. Nothing is limited before that.

## Connect your own server

Optional. A small private server passes your rules on to a browser extension and lets an assistant that speaks MCP
answer questions about your time. It fits Cloudflare's free plan. [server/README.md](server/README.md) starts from zero.

## Project layout

| Folder | What is in it |
|---|---|
| [`core/`](core) | Rules, decisions, time and recognition. Plain Kotlin without Android |
| [`app/`](app) | The Android app: `guard` (blocking), `data`, `health`, `sync`, `ui`, `widget` |
| [`server/`](server) | The optional server, in TypeScript |
| [`testing/`](testing) | Small stand-in apps for the emulator tests |
| [`docs/`](docs) | [How it works](docs/architecture.md), [how to extend it](docs/extending.md) and [how to release it](docs/releasing.md) |
| [`scripts/`](scripts) | Making the signing key, and signing |

Want to help? [CONTRIBUTING.md](CONTRIBUTING.md). Found a security problem? [SECURITY.md](SECURITY.md).

## Licence

[MIT](LICENSE). The fonts Karantina and IBM Plex Sans Hebrew are under the SIL Open Font License 1.1; their licences are
in [`app/src/main/res/raw`](app/src/main/res/raw).
