# How it works

Links lead to the file that shows it. Paths in link texts are shortened.

- [Two processes](#two-processes)
- [From an event to a closed app](#from-an-event-to-a-closed-app)
- [Leaving](#leaving)
- [Counting time](#counting-time)
- [Tightening and loosening](#tightening-and-loosening)
- [Staying alive](#staying-alive)
- [The way to the server](#the-way-to-the-server)

## Two processes

```mermaid
flowchart LR
  android([Android: windows, sound, screen]) --> guard
  subgraph g[Process :guard]
    guard[Guard] --> cover[Cover and pill]
    guard --> memory[(Rules and time in memory)]
  end
  subgraph m[Main process]
    ui[Screens] --> rules
    jobs[WatchdogJob, SyncJob]
  end
  rules[(rules.json, settings.json)] -- read --> guard
  memory -- in the background --> db[(usage.db)]
  db --> ui
  ui -- rules changed --> guard
  jobs -- are you there? --> guard
  jobs -- if connected --> server[Your own server]
```

Blocking runs in [`:guard`](../app/src/main/AndroidManifest.xml), a process of its own. The screens live in the main
process, so their memory and their crashes can't touch it.

- **Files.** Only the screens write rules and settings; the guard reads them
  ([`Stores`](../app/src/main/kotlin/enough/app/data/Stores.kt)). A write goes to a new file that is then renamed, and
  the last good version stays ([`JsonFile`](../app/src/main/kotlin/enough/app/data/JsonFile.kt)).
- **Messages.** "The rules changed" and "are you running?" are broadcasts that only this app can send or receive
  ([`GuardLink`](../app/src/main/kotlin/enough/app/guard/GuardLink.kt)).
- **History.** Both processes use one SQLite file, with a write-ahead log so that one can read while the other writes
  ([`UsageDatabase`](../app/src/main/kotlin/enough/app/data/UsageDatabase.kt)).

All decisions are in `core/`, which knows nothing about Android and is tested on any computer.

## From an event to a closed app

```mermaid
sequenceDiagram
  participant A as Android
  participant G as Guard (main thread)
  participant I as InsideWatch (own thread)
  participant D as Decider (core)
  A->>G: a window changed
  G->>G: which apps are visible?
  G-->>I: browser, or an app with a switched-off section: look inside
  G->>D: visit, now, usage
  D-->>G: allowed until…, or blocked by…
  alt blocked
    G->>A: show the cover, then leave the app
  else allowed
    G->>G: set one timer for the next change
  end
  I-->>G: website or section found: look again
```

1. **Listen.** [`GuardService`](../app/src/main/kotlin/enough/app/guard/GuardService.kt) hears only that windows
   changed. Changes *inside* apps are switched on while an app that has to be read is open, and off again after
   ([`EventFilter`](../app/src/main/kotlin/enough/app/guard/read/EventFilter.kt)).
2. **See.** [`WindowReader`](../app/src/main/kotlin/enough/app/guard/read/WindowReader.kt) asks for the window list, and
   [`VisibleApps`](../core/src/main/kotlin/enough/core/screen/VisibleApps.kt) tells the app in front from those beside
   it and floating videos. Android may still hand out the old list right after an app opens, so the guard looks again
   after 50 and 150 ms ([`GuardTimer`](../app/src/main/kotlin/enough/app/guard/GuardTimer.kt)). While the app in front
   hasn't said its name yet, nothing is closed
   ([`OwnerNames`](../app/src/main/kotlin/enough/app/guard/read/OwnerNames.kt)). After five seconds without a
   name, Android's own record is asked
   ([`FrontFromDiary`](../app/src/main/kotlin/enough/app/guard/read/FrontFromDiary.kt)).
3. **Look inside**, only where there is a reason
   ([`LookInside`](../core/src/main/kotlin/enough/core/screen/LookInside.kt)).
   [`BrowserReader`](../core/src/main/kotlin/enough/core/web/BrowserReader.kt) reads the address bar;
   [`SectionWatch`](../core/src/main/kotlin/enough/core/screen/section/SectionWatch.kt) recognises Reels, Stories and
   Shorts. This runs on a thread of its own, because an app that hangs may take seconds to answer
   ([`InsideWatch`](../app/src/main/kotlin/enough/app/guard/read/InsideWatch.kt)).
4. **Decide.** [`Decider`](../core/src/main/kotlin/enough/core/decide/Decider.kt) answers from memory: allowed until a
   moment, blocked by a rule until a moment, or a section that is switched off. If several rules apply, any of them can
   block.
5. **Close, or wait.** What isn't allowed goes to [`Closer`](../app/src/main/kotlin/enough/app/guard/Closer.kt).
   Otherwise one timer waits for the next moment at which something changes. There is no loop.

It all comes together in [`Guard.look`](../app/src/main/kotlin/enough/app/guard/Guard.kt). Nothing on this path waits
for the disk or the network: slow work goes to a [`Worker`](../app/src/main/kotlin/enough/app/guard/Worker.kt). A
failure in one part is caught, so it can't end the process
([`safely`](../app/src/main/kotlin/enough/app/guard/Safely.kt)).

Some apps are never closed, whatever a rule says: phone, emergency calls, alarms, settings, permission dialogs,
keyboards, home screens ([`ProtectedApps`](../core/src/main/kotlin/enough/core/screen/ProtectedApps.kt)). A call or an
alarm removes the cover at once ([`Interruptions`](../app/src/main/kotlin/enough/app/guard/Interruptions.kt)).

## Leaving

The message appears first, then the guard takes one step at a time and checks whether it worked.
[`ExitPlan`](../core/src/main/kotlin/enough/core/screen/ExitPlan.kt) lists the steps:

| What | Steps |
|---|---|
| App | Home |
| App in a small window | Home three times, Back, then a cover on that window only |
| Floating video | Dismiss twice, then a cover on that window only |
| Website | A clean page in the same browser, Back twice, then Home |
| Section of an app | Back twice, open the app at its first screen, then Home |
| Section of a website | Back, a clean page, then Home |

The clean page is Google's home page, or another one when a rule covers that
([`CleanPage`](../core/src/main/kotlin/enough/core/web/CleanPage.kt)). It keeps the browser usable; going Home would
bring the blocked page back every time the browser opens
([`Exits`](../app/src/main/kotlin/enough/app/guard/Exits.kt)). Xiaomi phones ignore a page that is opened from the
background unless the owner allows it, and don't say so. That is why Back comes next.

Inside an app, the guard takes the next step only after it looked again since the last one had its time
([`Closer`](../app/src/main/kotlin/enough/app/guard/Closer.kt)). The full cover leaves by itself
after 8 seconds, so it can never trap anybody ([`Cover`](../app/src/main/kotlin/enough/app/guard/cover/Cover.kt)).

## Counting time

- **While it is visible.** Time counts while something is on a screen that is on and unlocked. The length comes from a
  clock that nobody can set ([`UsageMeter`](../core/src/main/kotlin/enough/core/usage/UsageMeter.kt)).
- **In quarter hours.** Time is stored per target and quarter of an hour since 1970. Time zones are whole quarter hours
  away from UTC, so any start of day, trip or clock change is a plain sum
  ([`Bucket`](../core/src/main/kotlin/enough/core/usage/Bucket.kt)).
- **Saved every 30 seconds**, and as soon as nothing is counted any more
  ([`TimeKeeper`](../app/src/main/kotlin/enough/app/guard/TimeKeeper.kt)).
- **Gaps are filled** from Android's own record of opened apps
  ([`SystemUsage`](../app/src/main/kotlin/enough/app/data/SystemUsage.kt)). The two overlap, so the larger number wins
  and nothing counts twice.
- **A website is part of its browser's time.** When both are in one rule, it isn't added on top
  ([`Budget`](../core/src/main/kotlin/enough/core/rules/Budget.kt)).
- **A new day** starts at the owner's hour. After a change, one day lasts between 12 and 36 hours, so moving the start
  wins nothing ([`DayStart`](../core/src/main/kotlin/enough/core/time/DayStart.kt)).

## Tightening and loosening

A change is looser when some app, site or section could be open at some moment at which it was blocked before
([`Strictness`](../core/src/main/kotlin/enough/core/rules/Strictness.kt)):

- a section is switched on again, or blocking is paused, or
- one of the 10,080 minutes of the week is no longer covered by blocked hours, or
- a daily limit is no longer kept, for some weekday, by an equal or stricter one that counts at least the same things.

When it can't be ruled out, the change counts as looser.
[`RuleEditor`](../core/src/main/kotlin/enough/core/rules/RuleEditor.kt) is the one place where rules change, also for a
backup file. It answers "free" or "needs the text". The typed text accepts one letter at a time, so pasting does nothing
([`ChallengeAttempt`](../core/src/main/kotlin/enough/core/challenge/ChallengeAttempt.kt)).

A test makes 20,000 random edits and checks that no free one opens anything
([`TighteningNeverOpensTest`](../core/src/test/kotlin/enough/core/decide/TighteningNeverOpensTest.kt)).

## Staying alive

- **Android starts the guard**, also after a restart, because it is an accessibility service. A silent notification
  gives it more priority. It is there while the setting is on and blocking isn't paused
  ([`StatusLine`](../app/src/main/kotlin/enough/app/guard/StatusLine.kt)).
- **Every 15 minutes**, and after a restart or an update, a job in the main process asks the guard whether it works
  ([`WatchdogJob`](../app/src/main/kotlin/enough/app/health/WatchdogJob.kt)).
- **Switched off or killed?** Android says goodbye to a service that the owner switches off, and nothing to one that is
  killed. After a goodbye it stays off and nothing nags. Without one, or while Android's list still says that it is
  on, a notification says that blocking stopped
  ([`Diagnosis`](../app/src/main/kotlin/enough/app/health/Diagnosis.kt)).
- **Setup** knows where the needed settings are on different phones, and how sure it is
  ([`PhoneGuide`](../core/src/main/kotlin/enough/core/phone/PhoneGuide.kt)).

## The way to the server

Nothing is sent until the owner pastes a connection code, sees which address it leads to, and unlocks the phone once
more. After that [`SyncJob`](../app/src/main/kotlin/enough/app/sync/SyncJob.kt) runs every half hour, and about ten
seconds after a rule changed, when the phone is online.

1. [`Outbox`](../app/src/main/kotlin/enough/app/sync/Outbox.kt) picks the rows that the server hasn't confirmed.
2. [`Sender`](../app/src/main/kotlin/enough/app/sync/Sender.kt) sends them in pieces over HTTPS and marks each piece
   only after a yes. Sending one twice does no harm, because the same quarter hour replaces the earlier value.
3. The server checks everything before it saves anything ([`parseSync`](../server/src/sync/parseSync.ts)).
4. The browser extension reads the rules with a key that can do nothing else. Assistants sign in with OAuth and can only
   ask questions ([`tools`](../server/src/mcp/tools.ts)).

The phone's key is encrypted with one that stays in Android's key store
([`SecretBox`](../app/src/main/kotlin/enough/app/sync/SecretBox.kt)). The addresses and formats are in the [server's
README](../server/README.md#http-interface). What exactly is sent is in [PRIVACY.md](../PRIVACY.md).
