#!/usr/bin/env bash
# The guard blocks again after a restart of the phone.
source "$(dirname "$0")/../lib/all.sh"

load_rules "$(rules "$(limit "$PLAIN" 0)")"
adb reboot
sleep 10
wait_for_phone
shell wm dismiss-keyguard
wait_until 120 is_bound || fail "the guard didn't start with the phone"
be_talkative
open_app "$PLAIN"
# A phone that just started is busy, so opening the app can take long. What counts is how long it stays.
wait_until 60 cover_is_up || fail "the guard started but doesn't block"
wait_until 5 not is_in_front "$PLAIN" || fail "the app is still open"
log=$(in_front_log)
python3 "$lib/delays.py" "$PLAIN" 5000 <<<"$log" || fail "the app stayed open too long"
