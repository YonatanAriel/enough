#!/usr/bin/env bash
# The guard blocks again after a restart of the phone.
source "$(dirname "$0")/../lib/all.sh"

load_rules "$(rules "$(limit "$PLAIN" 0)")"
adb reboot
sleep 10
wait_for_phone
shell wm dismiss-keyguard
wait_until 120 is_bound || fail "the guard didn't start with the phone"
sleep 10
open_app_and_wait "$PLAIN"
wait_until 3 cover_is_up || fail "the guard started but doesn't block"
