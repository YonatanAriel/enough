# Extending it

The three things that change most often: browsers, sections of apps, and paths through phone settings. All three are
plain Kotlin in `core/`, so you can write and test them without the Android SDK:

```sh
./gradlew -PcoreOnly :core:test
```

## See what an app shows

The guard sees names and positions of screen elements. To look at the same thing, open the app on a phone or an emulator
with USB debugging and run:

```sh
adb shell uiautomator dump /sdcard/window.xml && adb pull /sdcard/window.xml
```

Look for `resource-id`, `class`, `bounds` and `scrollable`. The file holds everything on the screen, so check it for
private details before you share it. While the command runs, Android may pause accessibility services, Enough included.

## Add a browser

1. In the dump, find the element that shows the address, such as `com.example.browser:id/url_bar`.
2. Add the package and that name to [`Browsers.kt`](../core/src/main/kotlin/enough/core/web/Browsers.kt):
   - built on Chromium with `url_bar`: one line in `chromium`,
   - built on Firefox: one line in `firefox`,
   - anything else: a line in `others`. Several names are tried in order.
3. Add a case to [`BrowserReaderTest.kt`](../core/src/test/kotlin/enough/core/web/BrowserReaderTest.kt).
4. Try it on a phone: a normal page, typing in the address bar, scrolling until the bar hides, a new tab, a private tab.

A browser that isn't listed counts as an app. Its websites can't be told apart.

**A website that belongs to an app** goes into
[`CompanionSites.kt`](../core/src/main/kotlin/enough/core/web/CompanionSites.kt) and into the server's copy,
[`companionSites.ts`](../server/src/rules/companionSites.ts). A server test compares the two.

## Add a section detector

A section is a part of an app that can be switched off alone. The rule for every detector: **an unknown layout is no
section.** When an app changes, its section stays open, and the app itself never gets blocked by mistake.

1. Add the section to [`Section.kt`](../core/src/main/kotlin/enough/core/rules/Section.kt): the app, its website, and
   the first part of the path there. The path alone makes it work in browsers that show it.
2. Write a [`SectionDetector`](../core/src/main/kotlin/enough/core/screen/section/SectionScreen.kt).
   [`YouTubeSections`](../core/src/main/kotlin/enough/core/screen/section/YouTubeSections.kt) is the shortest example.
   Check that an element is visible *and* large enough: apps keep hidden copies, and show small previews in their feeds.
   If one look isn't enough, ask for another with `lookAgainMillis`.
3. Register it in [`SectionWatch.kt`](../core/src/main/kotlin/enough/core/screen/section/SectionWatch.kt). There is one
   detector for each app, so a second section of the same app goes into the existing one.
4. Add its name in both languages, in [`SectionWords.kt`](../app/src/main/kotlin/enough/app/ui/words/SectionWords.kt)
   and [`CoverText.kt`](../app/src/main/kotlin/enough/app/guard/cover/CoverText.kt). The compiler points to what is
   missing.
5. Add it to `SECTIONS` in the server's [`ruleSet.ts`](../server/src/rules/ruleSet.ts). Otherwise the server refuses
   rules that use it.
6. Test with a [`FakeNode`](../core/src/test/kotlin/enough/core/screen/FakeNode.kt) tree: the section, the rest of the
   app, and a small preview that must stay open.

View names are facts and may be looked up in other projects. Code from projects under another licence may not be copied.

## Add a phone guide

Setup shows the path to each setting, one tap per line.

1. Add the maker or system to [`PhoneSystem`](../core/src/main/kotlin/enough/core/phone/PhoneSystem.kt), with the way to
   recognise it.
2. Write a directions class. [`SamsungDirections`](../core/src/main/kotlin/enough/core/phone/SamsungDirections.kt)
   covers only what differs; everything else falls back to
   [`GeneralDirections`](../core/src/main/kotlin/enough/core/phone/GeneralDirections.kt).
3. Connect it in [`PhoneGuide`](../core/src/main/kotlin/enough/core/phone/PhoneGuide.kt).
4. Mark each path honestly: `OFFICIAL` when the maker describes it, `REPORTED` when a guide or an owner of a similar
   phone does, `UNCONFIRMED` for everything else. Name your source in the pull request.
5. Give the Hebrew name of a setting only when you have seen it on a phone or in the maker's texts. Leave it out
   otherwise.
6. If a page can be opened directly, add it to
   [`SettingsPages`](../app/src/main/kotlin/enough/app/health/setup/SettingsPages.kt), and its package to `<queries>` in
   the [manifest](../app/src/main/AndroidManifest.xml).
7. Extend [`PhoneGuideTest`](../core/src/test/kotlin/enough/core/phone/PhoneGuideTest.kt).
