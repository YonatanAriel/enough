# Releasing

Android only accepts an update that is signed with the same key as the app it replaces. So one key signs every release,
and the owner of this repository keeps it. **If the key or its password is lost, the app can never be updated again.**
Everybody would have to uninstall it, and lose their history, before installing one with a new key. Keep a backup.

## Once: make the key

1. On your own computer, in this folder:

   ```sh
   bash scripts/make-signing-key.sh
   ```

   It makes `~/enough-signing-key/enough.keystore`, outside the repository, and shows a password once.
2. Save the file **and** the password in your password manager. That is the backup.
3. On GitHub, open **Settings → Environments → New environment** and call it `release`. An environment is a set of
   secrets with a gate in front of it.
   - **Required reviewers**: yourself. Then every release waits for your click before it can reach the key.
   - **Deployment branches and tags → Selected**: the branch `main` and the tags `v*`.
4. Add two *environment secrets* there, as the script says: `ENOUGH_KEYSTORE_PASSWORD` and `ENOUGH_KEYSTORE_BASE64`.
   GitHub never shows them again, so they are no backup.

## Every time

1. Try the newest trial APK first. Every push to `main` builds one: **Actions → Android → the latest run →
   `enough-trial`**.
2. Start the release, in one of two ways:
   - **Actions → Release → Run workflow**, and type a version such as `1.4.2`; or
   - `git tag v1.4.2 && git push origin v1.4.2`
3. The tests run, then GitHub asks you to approve. After that the signed APK and its SHA-256 appear under **Releases**.
4. Install that APK on your own phone before you tell others. An emulator can't show how your phone treats it.

## Trial APKs and releases

Both are the small, fast release build. Only the signature differs.

| | Trial APK | Release |
|---|---|---|
| File | `enough-trial.apk` | `enough-1.4.2.apk` |
| Version | `0.0.1` | `1.4.2` |
| Signed with | a throwaway debug key, another one for each build | your key |

One can't replace the other, and one trial APK can't replace another. Make a backup file in the app, uninstall it, and
bring the backup back afterwards.

## Version numbers

`1.4.2` is what people see. Android compares a whole number, the version code, and refuses one that is lower. It is made
from the version: 1 × 1,000,000 + 4 × 1,000 + 2 = 1004002. So a higher version always has a higher code, wherever and
however often it is built. Each part goes up to 999. The workflow refuses a version that isn't higher than every
release before.

## How the key is protected

- One job builds and tests, without any secret. Another one, on a fresh machine, only signs and publishes.
- The key is there for one step, in a temporary file that is removed right after.
- Without a usable key the workflow stops. A local `./gradlew :app:assembleRelease` ends with
  `app-release-unsigned.apk`, which no phone installs.
- To sign one yourself: set `ENOUGH_KEYSTORE`, `ENOUGH_KEYSTORE_PASSWORD` and `ANDROID_HOME`, then run
  `bash scripts/sign-release.sh UNSIGNED_APK SIGNED_APK`.

To check a downloaded APK, compare `shasum -a 256 enough-1.4.2.apk` with the number on the release page.
