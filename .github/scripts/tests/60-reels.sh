#!/usr/bin/env bash
# Reels and stories are left with Back while the app stays open. A Reel from a chat may be watched, but not the next one.
source "$(dirname "$0")/../lib/all.sh"

app_is_open() { [[ $(front) == *"$REELS_CODE.MainActivity"* || $(front) == *"$REELS/$REELS_CODE.MainActivity"* ]]; }

swipe_up() {
  local size width height
  size=$(shell wm size | sed -n '$s/.*: //p')
  width=${size%x*} height=${size#*x}
  shell input swipe $((width / 2)) $((height * 7 / 10)) $((width / 2)) $((height * 3 / 10)) 150
}

load_rules "$(rules '' '"INSTAGRAM_REELS","INSTAGRAM_STORIES"')"
open_reels_app
stays_true 3 app_is_open || fail "the feed was closed"

for viewer in reels story; do
  open_viewer "$viewer"
  wait_until 6 has_taken_step BACK || fail "$viewer stays open"
  wait_until 5 app_is_open || fail "the app didn't stay open after $viewer"
  has_taken_step HOME && fail "$viewer led to the home screen"
  forget_log
  sleep 2
done

open_viewer chat
sleep 5
has_taken_step BACK && fail "a Reel from a chat was closed"
swipe_up
wait_until 5 has_taken_step BACK || fail "swiping on from a chat Reel is possible"
wait_until 5 app_is_open || fail "the app didn't stay open"
