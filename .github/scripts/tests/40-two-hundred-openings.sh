#!/usr/bin/env bash
# Opens a blocked app 200 times. Every single time it has to be closed, and quickly.
source "$(dirname "$0")/../lib/all.sh"

OPENINGS=200
load_rules "$(rules "$(limit "$PLAIN" 0)")"
forget_log
shell "for i in \$(seq $OPENINGS); do am start -n $PLAIN/$PLAIN.MainActivity >/dev/null 2>&1; sleep 0.8; done"
sleep 1
is_in_front "$PLAIN" && fail "the app is open at the end"

log=$(adb logcat -d -v epoch -b main -b system -b events </dev/null | grep -E "START u0|Displayed|Guard +:|wm_(set_resumed|on_top_resumed|pause)_")
python3 "$lib/delays.py" "$PLAIN" "$OPENINGS" <<<"$log" || fail "openings were missed"
