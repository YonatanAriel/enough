#!/usr/bin/env bash
# A blocked website is replaced by a clean page in real Chrome, and tabs don't pile up.
source "$(dirname "$0")/../lib/all.sh"

CHROME=com.android.chrome
PORT=9222

visit() { shell am start -a android.intent.action.VIEW -d "$1" "$CHROME" >/dev/null; }

tabs() { curl -s --max-time 5 "http://127.0.0.1:$PORT/json/list" | python3 -c '
import json, sys
print("\n".join(tab["url"] for tab in json.load(sys.stdin) if tab.get("type") == "page"))'; }

[[ $(shell pm list packages "$CHROME") == *"$CHROME"* ]] || skip "no Chrome on this emulator"
# Chrome reads this file only for the app chosen for debugging. It skips the welcome screens.
adb shell 'echo "_ --disable-fre --no-default-browser-check --no-first-run" > /data/local/tmp/chrome-command-line' </dev/null
shell am set-debug-app --persistent "$CHROME"

visit https://example.com/
wait_until 20 is_in_front "$CHROME" || fail "Chrome didn't open"
sleep 5
load_rules "$(rules "$(site_limit example.com 0)")"
wait_until 6 has_taken_step CLEAN_TAB || fail "the blocked site stays open"
stays_true 5 is_in_front "$CHROME" || fail "the whole browser was closed"
(($(count_steps CLEAN_TAB) == 1)) || fail "one clean page wasn't enough"

adb forward "tcp:$PORT" localabstract:chrome_devtools_remote >/dev/null
before=$(tabs | wc -l) || skip "Chrome doesn't tell its tabs"
for _ in 1 2 3; do
  forget_log
  visit https://example.com/
  wait_until 10 has_taken_step CLEAN_TAB || fail "the site opened again"
  sleep 3
done
after=$(tabs | wc -l)
echo "    tabs before: $before, after three more visits: $after"
((after <= before + 4)) || fail "tabs pile up"

forget_log
visit https://example.org/
sleep 5
(($(count_steps CLEAN_TAB) == 0)) || fail "another site was closed"
