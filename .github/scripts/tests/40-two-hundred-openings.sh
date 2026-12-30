#!/usr/bin/env bash
# Opens a blocked app 200 times, faster than anybody could. Every single time it has to leave, and quickly.
source "$(dirname "$0")/../lib/all.sh"

OPENINGS=200
# Far more than a phone needs. The emulator shares its computer with others and is slow at times.
LONGEST_MS=1500
load_rules "$(rules "$(limit "$PLAIN" 0)")"
forget_log
shell "for i in \$(seq $OPENINGS); do am start -n $PLAIN/$PLAIN.MainActivity >/dev/null 2>&1; sleep 0.8; done"
sleep 2
is_in_front "$PLAIN" && fail "the app is open at the end"

log=$(in_front_log)
python3 "$lib/delays.py" "$PLAIN" "$LONGEST_MS" <<<"$log" || fail "the app stayed open"
