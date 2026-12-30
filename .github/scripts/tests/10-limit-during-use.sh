#!/usr/bin/env bash
# A limit that runs out while the app is open closes it, without any touch.
source "$(dirname "$0")/../lib/all.sh"

load_rules "$(rules "$(limit "$PLAIN" 1)")"
open_app "$PLAIN"
wait_until 5 is_in_front "$PLAIN" || fail "the app didn't open"
stays_true 5 is_in_front "$PLAIN" || fail "the app was closed too early"
wait_until 65 cover_is_up || fail "the limit ran out and nothing happened"
wait_until 3 not is_in_front "$PLAIN" || fail "the app is still open under the cover"
