#!/usr/bin/env bash
# A blocked app is covered and left. Other apps, and settings, stay open.
source "$(dirname "$0")/../lib/all.sh"

load_rules "$(rules "$(limit "$PLAIN" 0),$(limit com.android.settings 0)")"
open_app "$PLAIN"
wait_until 3 cover_is_up || fail "no cover"
wait_until 3 not is_in_front "$PLAIN" || fail "the app is still open"
wait_until 12 not cover_is_up || fail "the cover doesn't go away"

open_app "$FLOATING"
stays_true 3 is_in_front "$FLOATING" || fail "an app without a rule was closed"

shell am start -a android.settings.SETTINGS >/dev/null
wait_until 5 is_in_front com.android.settings || fail "settings didn't open"
stays_true 3 is_in_front com.android.settings || fail "settings were closed"
