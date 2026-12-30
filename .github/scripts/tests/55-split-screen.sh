#!/usr/bin/env bash
# A blocked app in one half of a split screen is closed.
source "$(dirname "$0")/../lib/all.sh"

split() { shell dumpsys activity service SystemUIService WMShell splitscreen "$@" >/dev/null; }

task_of() {
  local all
  all=$(shell dumpsys activity recents)
  sed -nE "s/.*Task\{[^#]*#([0-9]+).*$1.*/\1/p" <<<"$all" | sed -n 1p
}

both_visible() {
  local all
  all=$(shell dumpsys window visible-apps)
  [[ $all == *"$PLAIN/"* && $all == *"$REELS/"* ]]
}

(($(android_version) >= 33)) || skip "no command for split screen"
open_app "$PLAIN"
sleep 2
open_reels_app
sleep 2
split moveToSideStage "$(task_of "$PLAIN")" 0
wait_until 5 both_visible || skip "split screen didn't start"

load_rules "$(rules "$(limit "$PLAIN" 0)")"
wait_until 5 cover_is_up || fail "the blocked half stays open"
wait_until 5 not both_visible || fail "both halves are still open"
