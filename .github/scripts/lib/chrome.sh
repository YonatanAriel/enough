# What the tests ask of Chrome. Sourced, not run.

# shellcheck disable=SC2034  # the tests use this name too
CHROME=com.android.chrome

# prepare_chrome [HOST]   HOST is a made-up name that Chrome then looks for on the phone itself.
prepare_chrome() {
  local flags="_ --disable-fre --no-default-browser-check --no-first-run"
  [[ $(shell pm list packages "$CHROME") == *"$CHROME"* ]] || skip "no Chrome on this emulator"
  [[ -z ${1:-} ]] || flags+=" --host-resolver-rules=\"MAP $1 127.0.0.1\""
  # Chrome reads this file only when it starts, and only as the app chosen for debugging.
  adb shell "echo '$flags' > /data/local/tmp/chrome-command-line" </dev/null
  shell am set-debug-app --persistent "$CHROME"
  shell am force-stop "$CHROME"
  # Otherwise Chrome hides the page behind a question about notifications.
  (($(android_version) < 33)) || shell pm grant "$CHROME" android.permission.POST_NOTIFICATIONS
}

visit() { shell am start -a android.intent.action.VIEW -d "$1" "$CHROME" >/dev/null; }
