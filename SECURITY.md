# Security

## Report a problem

Please don't open a public issue. On GitHub, open this repository's **Security** tab and choose **Report a
vulnerability**. Only the maintainers can read it. Say what you did, what happened, and which version it was. Leave out
your own history and keys.

This is a small free project, so there is no promised answer time and no reward. Only the newest version gets fixes.

## What it protects, and from whom

| Threat | What stands against it |
|---|---|
| Another app on the phone reads the history or changes rules | Files are in the app's private storage. Messages between its two processes can't come from other apps. The only parts others can open are the main screen and the accessibility service, and only Android may connect to that one |
| Another app exempts itself from blocking | Apps that are never blocked are asked from Android, and for phone, clock and settings only those that came with the phone count. The same goes for home screens, and the one in use |
| Another app puts its name on a blocked app's window | A second name for a window counts only when the window itself confirms it. A window that never says whose it is gets its name from Android's record of opened apps after five seconds. Without usage access it stays open |
| A damaged or hostile backup file | Limits on size and entries, every value is checked, and a file that loosens rules needs the typed text. A file never changes what is recorded or sent, or when the alert comes, and can't bring time that is still to come |
| Somebody gets you to paste the code of their server | The app shows the whole address, with port and path, and what goes there, and asks for the phone's lock before it connects. The address stays in the settings |
| Somebody reads or changes what is sent | HTTPS only. Redirects aren't followed, so the key can't travel elsewhere |
| A copy of the phone's files | The server's key is encrypted with one from Android's key store. The history isn't encrypted beyond what the phone does itself |
| A stranger finds the server | Every address that returns data needs a key or a token. The server stores only their hashes. Somebody who knows the address can still use up the free plan's daily requests. That stops syncing until the next day, not blocking. [More](server/README.md#what-it-can-and-cant-do) |
| A leaked extension key or assistant token | Both can only read, and neither can change a rule |

## What it doesn't protect against, on purpose

- **You.** The typed text is a pause, not a lock. You can always switch Enough off in Android's settings, uninstall it,
  or use an app or a browser that no rule covers. Ways around your own rules are ordinary bugs: please open an issue.
- **Someone with your unlocked phone**, or a phone that is rooted or infected.
- **Whoever controls your Cloudflare account**, and Cloudflare itself.

It isn't made for watching or limiting another person.

## For contributors

- No secrets in the repository. Only the last step of a release sees the signing key, on a machine that builds nothing.
  [More](docs/releasing.md#how-the-key-is-protected)
- The debug build has a door through which tests load rules. Only `adb` can use it, and the build fails if it gets into
  a release.
- The server has no runtime dependencies. The guard's own code uses only Android, Kotlin and kotlinx.serialization.
