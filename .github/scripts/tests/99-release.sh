#!/usr/bin/env bash
# The small release build also starts, as an update of the app before it, and names no app in the log, even when a
# developer asks. It takes no rules from adb, so this comes last.
source "$(dirname "$0")/../lib/all.sh"

release=$(find "$APKS" -name enough-trial.apk | sed -n 1p)
[[ -n $release ]] || skip "no release build here"
adb install -r "$release" </dev/null >/dev/null || fail "it can't replace the debug build"
wait_until 60 is_bound || fail "blocking stops after an update"
[[ -n $(guard_process) ]] || fail "the guard doesn't run"

be_talkative
forget_log
shell am start -n "$APP/$APP.ui.MainActivity" >/dev/null
wait_until 20 is_in_front "$APP" || fail "the app doesn't open"
stays_true 5 is_in_front "$APP" || fail "the app closes by itself"
[[ $(guard_log) != *"$APP"* ]] || fail "it writes down which apps are open"
