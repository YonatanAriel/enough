#!/usr/bin/env bash
# A floating window is closed when its app is blocked, whether it floats already or starts to.
source "$(dirname "$0")/../lib/all.sh"

open_app "$FLOATING"
wait_until 5 is_in_front "$FLOATING" || fail "the app didn't open"
sleep 1
go_home
wait_until 5 is_floating "$FLOATING" || skip "this emulator doesn't float windows"
load_rules "$(rules "$(limit "$FLOATING" 0)")"
wait_until 5 not is_floating "$FLOATING" || fail "the floating window stays"
# Android is still closing it. Opened now, it would be closed by that and not by us.
sleep 3

open_app "$FLOATING"
wait_until 3 cover_is_up || fail "no cover"
sleep 1
wait_until 5 not is_floating "$FLOATING" || fail "blocking the app left it floating"
