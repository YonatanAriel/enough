#!/usr/bin/env bash
# A blocked page that never stops changing is really gone after ten seconds. The page itself says whether it is visible.
source "$(dirname "$0")/../lib/all.sh"
source "$lib/chrome.sh"

HOST=busy.example
PORT=8099

page_is_visible() { (($(curl -s --max-time 2 "http://127.0.0.1:$PORT/seen" || echo 9999) < 1000)); }

prepare_chrome "$HOST"
python3 "$lib/busy-site.py" "$PORT" &
site=$!
trap 'kill "$site"; adb reverse --remove "tcp:$PORT" || true' EXIT
adb reverse "tcp:$PORT" "tcp:$PORT" >/dev/null

visit "http://$HOST:$PORT/"
wait_until 30 page_is_visible || fail "the page didn't open"
stays_true 3 page_is_visible || fail "the page was closed without a rule"

load_rules "$(rules "$(site_limit "$HOST" 0)")"
wait_until 10 not page_is_visible || fail "the page is still there"
stays_true 5 not page_is_visible || fail "the page came back"
kill -0 "$site" || fail "the test's own web server stopped"
is_in_front "$CHROME" || fail "the whole browser was closed"
