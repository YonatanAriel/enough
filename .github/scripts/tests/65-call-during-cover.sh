#!/usr/bin/env bash
# A call that comes in while the cover is up removes it at once.
source "$(dirname "$0")/../lib/all.sh"

load_rules "$(rules "$(limit "$PLAIN" 0)")"
open_app "$PLAIN"
wait_until 3 cover_is_up || fail "no cover"
trap 'adb emu gsm cancel 5550100 >/dev/null || true' EXIT
adb emu gsm call 5550100 >/dev/null
# The cover would leave by itself after 8 seconds, so only a quick answer counts.
wait_until 4 not cover_is_up || fail "the cover hides the call"

open_app "$PLAIN"
wait_until 4 not is_in_front "$PLAIN" || fail "a blocked app stays open during a call"
cover_is_up && fail "a cover came up during the call"
exit 0
