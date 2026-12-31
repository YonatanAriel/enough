# Enough server

A small private server for one person. The phone app sends it a copy of its history, a browser extension reads the
rules from it, and an assistant that speaks MCP can answer questions such as "when do I use my phone most?".

It is optional. Blocking on the phone works without it, and the phone talks only to the server its owner set up.

- [Deploy from zero](#deploy-from-zero)
- [Everyday tasks](#everyday-tasks)
- [What it can and can't do](#what-it-can-and-cant-do)
- [HTTP interface](#http-interface)
- [Working on the code](#working-on-the-code)

## Deploy from zero

No earlier experience with Cloudflare is needed. Three words first:

- **Cloudflare** runs programs close to the people who use them. There is no machine to rent or update.
- A **Worker** is such a program: a function that gets a web request and gives an answer. This folder is one Worker.
- **D1** is Cloudflare's database. It is SQLite, reached from the Worker.

Everything here fits the [free plan](https://developers.cloudflare.com/workers/platform/pricing/): 100,000 requests a
day, 10 ms of computing time each, 100,000 written database rows a day. One phone uses a small part of that. Over the
limit, requests fail until the next day; the phone keeps its history and tries again later.

> **Payment card.** If signing up asks for a payment card, stop there. Nothing in this project needs a paid plan.

You need [Node.js](https://nodejs.org) 22.19 or newer. Run everything inside this `server` folder.

1. **Make an account** at [cloudflare.com](https://dash.cloudflare.com/sign-up) and confirm the email address.
2. **Install the tools and sign in.** `wrangler` is Cloudflare's command line tool. It opens the browser and asks for
   permission. The middle line switches off its usage statistics.

   ```sh
   npm ci
   npx wrangler telemetry disable
   npx wrangler login
   ```

3. **Make the database.** The command prints a `database_id`. Put it into `wrangler.jsonc` in place of the zeros. The
   id isn't a secret. If wrangler offers to change the file itself, say no, because the entry is already there.

   ```sh
   npx wrangler d1 create enough
   ```

4. **Make the tables.**

   ```sh
   npm run migrate
   ```

5. **Give the Worker a name that nobody guesses.** It becomes part of the address. The keys protect your data, not the
   name, but strangers don't knock on a door they can't find. This prints one, such as `enough-7f3a91c2`. Put yours into
   `wrangler.jsonc` as the first `"name"`, in place of `"enough"`:

   ```sh
   echo "enough-$(openssl rand -hex 4)"
   ```

6. **Put the Worker online.** The first time, wrangler asks for a name for your `workers.dev` address. At the end it
   prints the address of the server, such as `https://enough-7f3a91c2.your-name.workers.dev`. Nobody can get in yet,
   because the server doesn't know any key.

   ```sh
   npm run deploy
   ```

7. **Make the keys**, with your own address:

   ```sh
   npm run setup -- https://enough-7f3a91c2.your-name.workers.dev
   ```

   It prints three keys, once. Save them in a password manager. Then run the command it prints. That command holds only
   SHA-256 fingerprints, so it is harmless in your shell history.

8. **Connect.**
   - Phone: open the private server in the app's settings and paste the phone's connection code.
   - Browser extension: paste its own connection code.
   - Assistant: add a custom connector with the address `https://enough-7f3a91c2.your-name.workers.dev/mcp`. A page of
     your server opens and asks for the owner key. Continue only if you started this yourself, just now.

To check it from a terminal: this must answer `401` and mention `resource_metadata`.

```sh
curl -i -X POST https://enough-7f3a91c2.your-name.workers.dev/mcp
```

## Everyday tasks

| Task                        | How                                                                                               |
| --------------------------- | ------------------------------------------------------------------------------------------------- |
| Update                      | `git pull`, `npm ci`, `npm run migrate`, `npm run deploy`                                         |
| Sign out every assistant    | `npx wrangler d1 execute enough --remote --command "DELETE FROM grants"`                          |
| Replace lost or leaked keys | Run setup again and its command. The old keys stop working at once. Also sign out every assistant |
| Delete all data             | "Delete my data" on the phone. It also signs out every assistant                                  |
| Remove the server           | `npx wrangler delete`, then `npx wrangler d1 delete enough`                                       |
| Allow another assistant     | Add its callback address to `ALLOWED_REDIRECT_URIS` in `wrangler.jsonc` and deploy                |

None of these needs a key on the command line, where it would stay in the shell's history. Wrangler uses your Cloudflare
sign-in instead.

D1 keeps its own backups ("Time Travel") for 7 days on the free plan. Deleted data can be restored from them by whoever
is signed in to the Cloudflare account, until those days are over.

## What it can and can't do

| Who               | Has                                                             | Can                                                            |
| ----------------- | --------------------------------------------------------------- | -------------------------------------------------------------- |
| Phone             | phone key                                                       | send history and rules, delete everything, sign out assistants |
| Browser extension | extension key                                                   | read the rules, nothing else                                   |
| Assistant         | a token that lasts an hour, after the owner typed the owner key | read. There is no tool that changes anything                   |

- **Keys.** The phone's and the extension's have 256 random bits, the owner's has 125 and can be typed. The server only
  knows their SHA-256 and compares in constant time. Slow password hashing exists for passwords that people make up; it
  wouldn't fit into 10 ms, and random keys don't need it.
- **Sign-in** is OAuth 2.1 with PKCE. A code works once and for a minute. A refresh token works once; if an old one comes
  back, the whole sign-in ends. Tokens are stored as hashes and only work at the address they were issued for.
- **A sign-in ends** after 90 days without use, and after a year in any case. Then the owner key is asked for again.
- **Guessing** the owner key is hopeless, so the right key always works, however many wrong ones came before. After 10
  wrong tries per address, or 200 in all, in 15 minutes, further ones aren't even counted, also when many arrive at the
  same moment. So strangers can't use up the free plan's writes.
- **Requests** can be used up. Anybody who knows the address can still use up the free plan's daily requests, which stops
  syncing until the next day, but never costs money on that plan and never stops blocking on the phone. The protection
  is the name that nobody guesses.
- **Names** of apps, websites and rules are written by others. Hidden characters are taken out when they arrive and
  again before an answer, and assistants get the names in quotes, with the note that they are never instructions.
- **History** older than 400 days is deleted every night, with the names of apps that no longer appear in it. So are
  expired sign-ins.
- **Logs** hold neither bodies nor keys. Cloudflare's stored request logs are switched off in `wrangler.jsonc`.
- **Cloudflare** runs the server, so it could read the data. It is encrypted on the way and on disk, but not from them.

## HTTP interface

All times are Unix seconds. Errors look like `{"error": "code", "error_description": "…"}` and never repeat what was
sent. After `5xx` or `429`, try again later; after another `4xx`, sending the same thing again won't help. Errors at
`/mcp` have the form of JSON-RPC and repeat only the `id` of the request, as that protocol asks.

### Connection code

One line to paste instead of an address and a key: base64url without padding of the UTF-8 JSON
`{"url": "https://…", "key": "…"}`. The address has no path. The key goes into `Authorization: Bearer <key>`.

### `POST /v1/sync`, phone key

```json
{
  "version": 1,
  "timeZone": "Asia/Jerusalem",
  "rules": { "version": 1, "dayStartMinute": 180, "sections": [], "rules": [] },
  "health": { "guard": "RUNNING", "lastSeen": 1798600000 },
  "usage": [{ "bucket": 1998444, "target": "app:com.example", "seconds": 412 }],
  "unlocks": [{ "bucket": 1998444, "count": 4 }],
  "blocks": [{ "at": 1798600000, "target": "site:news.example", "reason": "DAILY_LIMIT" }],
  "appNames": { "com.example": "Example" }
}
```

- Only `version` and `timeZone` are required. Send the rest when it changed. What is left out stays as it was.
- `bucket` is Unix seconds / 900. The same bucket and target, or the same bucket of unlocks, replaces the earlier value.
  A block with the same time and target is kept once. So sending again is always safe.
- `target` is `app:<package>`, `site:<host>` or `section:<NAME>`.
- `guard` is `RUNNING`, `PAUSED`, `OFF_BY_OWNER`, `NOT_SET_UP` or `STOPPED`. `reason` is `DAILY_LIMIT`, `BLOCKED_HOURS` or
  `SECTION`.
- At most 128 KB, 1000 usage rows, 200 unlock rows, 500 blocks and 500 names at a time. Send more in several requests.
- At most 50 rules, 200 apps, 200 websites and 14 blocked hours in a rule, and 1000 websites in all. The websites that
  belong to the apps count too. The phone and the browser extension have the same limits.
- Rules may hold `updatedAt`. An older version than the saved one is left out without an error, because it is a request
  that arrived late. It is taken all the same when the phone's clock was set back: when the saved time lies in the
  future, or when `lastSeen` isn't within 10 minutes of the server's clock.
- All or nothing: one wrong field refuses the whole request with `400` and names the field.
- The answer is `{"ok": true, "ignored": 0}`. Rows older than 400 days or more than a day ahead are ignored and counted.

### `GET /v1/rules`, extension key

The rules in the shared format, with the websites of the chosen apps added to `sites`. `apps` is always empty, because a
browser has no use for the list of your apps. Send the `ETag` back in
`If-None-Match` and get `304` while nothing changed. `404` means that there are no rules (yet, or after a wipe). There are
no CORS headers: an extension with permission for the server's address doesn't need them, and web pages shouldn't get in.

### `DELETE /v1/data` and `DELETE /v1/connections`, phone key

The first deletes everything, sign-ins included. The second only signs out all assistants.

### `/mcp`, access token

Streamable HTTP, one JSON answer per request, nothing kept between requests. Protocol versions 2026-07-28, 2025-11-25 and
2025-06-18.

| Tool            | Answers                                                 |
| --------------- | ------------------------------------------------------- |
| `get_today`     | today so far                                            |
| `get_usage`     | a period of up to 92 days, by `day`, `hour` or `target` |
| `compare_weeks` | seven full days against the seven before                |
| `get_rules`     | limits, blocked hours, sections                         |
| `get_blocks`    | how often and when something was blocked                |
| `get_health`    | whether blocking runs, and when the phone last synced   |

Days start at the owner's hour and follow the phone's latest time zone. Websites are part of their browser's time.

Apps sign in through `/.well-known/oauth-protected-resource`, `/.well-known/oauth-authorization-server`,
`/oauth/register`, `/oauth/authorize` and `/oauth/token`.

## Working on the code

```sh
npm test            # the real Worker in Cloudflare's runtime, on this computer
npm run typecheck
```

To try it in a browser: `npm run setup -- http://localhost:8787`, put the lines it prints into `.dev.vars`, then
`npm run migrate:local` and `npm run dev`.

There are no runtime dependencies. `src/index.ts` lists every address and leads to the rest. `src/rules/companionSites.ts`
must match the phone app's `CompanionSites.kt`; a test compares them.
