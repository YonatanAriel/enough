# Contributing

Bug reports, translations, browsers and phone guides are the most useful help. [How it works](docs/architecture.md) and
[how to extend it](docs/extending.md) are good places to start.

**Reporting a bug?** Say which phone, Android version and app version, what you did, and what happened. "It didn't
block" helps most with the name of the app or browser and its version. Security problems go [here](SECURITY.md).

**Changing code?** Open an issue first for anything larger than a fix.

1. Work on a branch called `feature/…`. Keep commits small, one idea each.
2. Logic goes into `core/`, with tests whose names say what should happen. Android code stays thin.
3. Run the tests:

   ```sh
   ./gradlew -PcoreOnly :core:test          # needs only a JDK
   ./gradlew :app:assembleDebug             # needs the Android SDK
   cd server && npm ci && npm run typecheck && npm test
   ```

   The emulator tests run on GitHub, or against your own emulator: build the [stand-in apps](testing/README.md), put all
   APKs into one folder, and run `bash .github/scripts/run-tests.sh FOLDER`. They change settings and rules, so
   they stop at once on anything that isn't an emulator.

**Style**

- Small files with one job, and names from the domain. Warnings are errors in `core`.
- Comments say why, not what.
- Every text on the screen is in English *and* Hebrew. The Hebrew speaks to everyone, without gendered commands.
- Neutral words: no guilt, no scores.

**What won't be added:** trackers, ads, accounts, anything that keeps the owner from switching the app off, and
libraries in the blocking process without a very good reason.

By contributing you agree that your work is published under the [MIT licence](LICENSE).
