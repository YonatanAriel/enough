#!/usr/bin/env bash
# Blocked hours close an app that is opened, and one that is already open when they start.
source "$(dirname "$0")/../lib/all.sh"

now=$(minute_now)
load_rules "$(rules "$(hours "$PLAIN" $(((now + 1439) % 1440)) $(((now + 60) % 1440)))")"
open_app "$PLAIN"
wait_until 3 cover_is_up || fail "opened during blocked hours"

no_rules
go_home
wait_until 12 not cover_is_up || fail "the cover doesn't go away"
now=$(minute_now)
load_rules "$(rules "$(hours "$PLAIN" $(((now + 2) % 1440)) $(((now + 60) % 1440)))")"
open_app "$PLAIN"
stays_true 20 is_in_front "$PLAIN" || fail "closed before the blocked hours"
wait_until 110 cover_is_up || fail "still open after the blocked hours started"
