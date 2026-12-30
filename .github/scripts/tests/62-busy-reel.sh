#!/usr/bin/env bash
# A Reel that keeps moving, and whose first Back only closes the comments, is really gone after ten seconds.
source "$(dirname "$0")/../lib/all.sh"

has_gone_back_twice() { (($(count_steps BACK) >= 2)); }

reel_is_left() { has_gone_back_twice && feed_is_open; }

load_rules "$(rules '' '"INSTAGRAM_REELS"')"
open_reels_app
wait_until 5 feed_is_open || fail "the feed didn't open"
open_viewer busy
wait_until 10 reel_is_left || fail "the Reel is still there"
stays_true 3 feed_is_open || fail "the app didn't stay open"
