#!/usr/bin/env bash
# Android brings the guard back after its process was killed, and it blocks again.
source "$(dirname "$0")/../lib/all.sh"

load_rules "$(rules "$(limit "$PLAIN" 0)")"
before=$(guard_process)
[[ -n $before ]] || fail "the guard wasn't running"
shell su 0 kill -9 "$before"

is_new_process() {
  local now
  now=$(guard_process)
  [[ -n $now && $now != "$before" ]]
}
wait_until 60 is_new_process || fail "the guard didn't come back"
wait_until 30 is_bound || fail "the guard came back without being connected"
sleep 2
open_app "$PLAIN"
# Its first cover takes longer than the next ones, most of all on a slow emulator.
wait_until 20 cover_is_up || fail "the guard came back but doesn't block"
