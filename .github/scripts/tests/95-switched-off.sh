#!/usr/bin/env bash
# Switched off by the owner means off. It doesn't come back by itself.
source "$(dirname "$0")/../lib/all.sh"

load_rules "$(rules "$(limit "$PLAIN" 0)")"
trap switch_on EXIT
switch_off
wait_until 10 not is_bound || fail "still connected"
sleep 2
open_app "$PLAIN"
stays_true 20 is_in_front "$PLAIN" || fail "an app was closed although blocking is off"
is_bound && fail "it switched itself on again"
exit 0
