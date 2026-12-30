# Stand-in apps

Small apps that the emulator tests open, close and swipe through. They are never shipped.

| Module | Package | What it does |
|---|---|---|
| `plain` | `enough.testing.plain` | Shows one line of text |
| `floating` | `enough.testing.floating` | Turns into a floating window when it is left |
| `reels` | `com.instagram.android` | A test double with the same package name and view names as the real app, and nothing else of it. One of its Reels moves all the time |

The real Instagram isn't available on emulators, and its layout changes without notice. The double proves that the guard
does the right thing with the views we know. Whether the real app still has those views can only be checked on a phone.

Don't install `reels` on a phone that has the real app: both use the same package name.

Build them with `./gradlew -Pstandins :testing:plain:assembleDebug :testing:floating:assembleDebug :testing:reels:assembleDebug`.
