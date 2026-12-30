# Enough · די

A screen-time blocker for Android. You choose daily limits and blocked hours for apps and websites, or switch off only
Reels, Stories or Shorts, and Enough closes them when your own rule says so. It works offline, in Hebrew and English,
with no ads, no trackers and no account.

| | | |
|---|---|---|
| ![Home: the day so far and the time left for each rule](docs/screens/home.png) | ![Rules and the switches for parts of apps](docs/screens/rules.png) | ![The rule editor](docs/screens/rule-editor.png) |
| ![Typing a text before a rule allows more](docs/screens/typing.png) | ![Insights: weeks, hours and apps](docs/screens/insights.png) | ![Home in Hebrew, dark](docs/screens/home-hebrew-dark.png) |

*Made-up data.*

## Status

**Early. Not yet tested on real phones.**

| What | State |
|---|---|
| Rules, time, recognising browsers and sections (`core/`) | Unit tests, all passing |
| Server (`server/`) | Tests in Cloudflare's own runtime, on a computer, all passing |
| Blocking on Android | [Emulator tests](.github/scripts/tests) on Android 13, 14 and 16: apps, hours, websites in Chrome, stand-in Reels, split screen, floating videos, calls, restarts |
| Storage, sync and screen logic (`app/src/test`) | Unit tests, all passing |
| Real Instagram, Facebook and YouTube; battery; phones that stop background apps | Not tested |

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

1. Open the APK on the phone and allow the installation.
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
