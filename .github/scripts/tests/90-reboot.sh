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
# A phone that just started is busy with other things. Blocking may be slow then, but it has to work.
wait_until 60 cover_is_up || fail "the guard started but doesn't block"
wait_until 10 not is_in_front "$PLAIN" || fail "the app is still open"
in_front_log | python3 "$lib/delays.py" "$PLAIN" 20000 || fail "the app stayed open too long"

sleep 20
wait_for_calm
wait_until 30 not cover_is_up || { window_list | grep EnoughCover >&2; fail "the cover doesn't go away"; }
forget_log
open_app "$PLAIN"
wait_until 5 cover_is_up || fail "blocks only right after the start"
sleep 3
# Longer than for an app that ran before: Android calls this one "in front" long before it has drawn anything.
in_front_log | python3 "$lib/delays.py" "$PLAIN" 3000 || fail "the app stayed open"
