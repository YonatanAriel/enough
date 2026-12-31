# Privacy

Enough has no account, no ads, no trackers, no analytics and no crash reports. Nobody but you gets your data, and you
can check that in the code.

An app that closes other apps needs a powerful permission: Android's **accessibility service** can see what is on the
screen. This page says exactly what Enough does with it.

## What it reads

| What | When | What for |
|---|---|---|
| Which windows are open, their app, size and position | While the screen is on and unlocked | To know which app is in use |
| The address bar of a browser, and whether the page is private | While a [known browser](core/src/main/kotlin/enough/core/web/Browsers.kt) is open, and a rule, a switched-off section or the insights need websites | To know which website is open |
| Names, types, positions and descriptions of screen elements | Only in Instagram, Facebook and YouTube, and only while one of their sections is switched off | To recognise Reels, Stories and Shorts |
| Whether a call, a ringtone or an alarm sounds. Not the sound itself | While blocking runs | To get out of the way |
| Android's record of which apps were open, and of unlocks | After a start, when the screens open, before sending to your server, and when a window doesn't say whose it is | To fill gaps, and to know which app is open |
| Names and icons of the apps that can be opened from the home screen | When you pick apps, and to show names | To show them |

Descriptions and the address bar can hold words. They are compared in memory and dropped.

## What it keeps, on the phone

- **Time** per app, website and section, in quarter hours. In a browser, a section such as Shorts counts only as its
  website.
- **Blocks**: when, what, and whether it was a limit, blocked hours or a section.
- **Unlocks**: how many in each quarter hour.
- **Your rules and settings**, and when blocking last started and was switched off.
- If you connect a server: its address, its key, and what was sent. The key is encrypted with one that stays in the
  phone's key store. Disconnecting deletes the address and the key. Only while servers still
  have to delete your history, their addresses are kept (at most 20), so that they can be told when you connect them
  again.

Of a website, only the host is kept, such as `example.com`. You can switch that off in the settings; then only websites
that you named in a rule are kept, because a limit can't be counted otherwise.

The same goes for **private tabs, as far as Enough can tell**. Firefox Focus and Tor Browser always count as private. In
Chrome and browsers built on it, Enough looks for the sign that marks a private tab. That is a best effort: a browser
can change or hide that sign. In all other browsers private tabs look like any other. To be sure, switch off the
recording of websites.

History older than 400 days is deleted. "Delete my history" deletes it at once; while there is a daily limit, today
stays, because deleting it would hand out the day's minutes again. Uninstalling deletes everything.

Android's cloud backup and phone-to-phone transfer are switched off for this app. **A backup file that you save yourself
isn't encrypted.** It holds your rules, settings and history, but not the server's key.

## What it never keeps or sends

- Full web addresses, page titles, searches
- What you type or read, messages, passwords
- Pictures of the screen
- Your location, contacts or files

The app writes a few lines to Android's own log, such as "step HOME". They are written without names of apps, websites
or keys, and other apps can't read them. Only a developer's build can be asked to name apps and websites there, and never
a private page.

## What it sends

**Without a server of your own: nothing.**

If you connect one, the app sends to that address only, over HTTPS:

- your rules, with their names,
- time per app, website and section, in quarter hours. You can leave out the websites; then nothing about them is sent
  except the ones in your rules,
- blocks and unlock counts,
- the names of the apps in that history,
- whether blocking runs, and the phone's time zone.

It doesn't tell the phone's model or Android version. Before it connects, it shows the address, says what will go there,
and asks for the phone's lock, if there is one. While it is connected, the settings show the address.

"Delete my history" deletes it on the server too. If the server doesn't answer, it is asked again. If it refuses the
key, the app says that your data is still there. Disconnecting stops the sending; what the server already has stays
there.

A backup file can't switch on the recording or sending of websites, can't silence the alert, and holds no connection.

Three more things to know about the server:

- Every night it deletes history older than 400 days, and the names of apps that no longer appear in it.
- It runs in your Cloudflare account. Cloudflare could technically read it.
- If you let an assistant ask it questions, the answers go to the company behind that assistant.

One request isn't from the app, but caused by it: when a website is blocked, your browser opens
`https://www.google.com/`, so that the blocked page doesn't stay open. If one of your rules covers Google, it is
DuckDuckGo, Bing or `example.com` instead.

## Permissions

| Permission | Why |
|---|---|
| Accessibility service | See above. It is what blocks |
| Usage access | Android's record of opened apps, to fill gaps and to name a window that doesn't answer |
| Notifications | Time left, "blocking stopped", weekly summary |
| Foreground service, start after a restart | So that the phone doesn't stop blocking |
| Vibration | One short buzz a minute before the end |
| Internet, network state | Only for your own server |

The list is in the [manifest](app/src/main/AndroidManifest.xml).
