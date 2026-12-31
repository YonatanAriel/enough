# What the tests ask of the phone. Sourced, not run.

# shellcheck disable=SC2034  # other files use these names
{
  APP=enough.app
  SERVICE=$APP/enough.app.guard.GuardService
  PLAIN=enough.testing.plain
  FLOATING=enough.testing.floating
  REELS=com.instagram.android
  REELS_CODE=enough.testing.reels
}

# Reads everything first: a reader that stops early would make adb fail.
shell() { adb shell "$@" </dev/null | tr -d '\r'; }

# The tests change settings and rules, so they never touch a phone that somebody uses.
only_on_emulator() {
  adb wait-for-device
  is_emulator || fail "this isn't an emulator. Nothing was changed"
}

is_emulator() { [[ $(shell getprop ro.boot.qemu) == 1 || $(shell getprop ro.kernel.qemu) == 1 ]]; }

wait_for_phone() {
  adb wait-for-device
  wait_until 240 phone_has_started || fail "the phone didn't start"
}

# For half a minute to a few minutes after a start, Android updates and optimizes its own apps, and everything is slow.
# Nothing measured then says anything about the guard.
wait_for_calm() {
  wait_until 240 is_calm || true
  echo "    load: $(shell cat /proc/loadavg)"
}

# Fewer programs want to run than there are processors.
is_calm() {
  local load
  load=$(shell cat /proc/loadavg)
  ((${load%%.*} < $(shell nproc)))
}

phone_has_started() { [[ $(shell getprop sys.boot_completed) == 1 ]]; }

go_home() { shell input keyevent KEYCODE_HOME; }

open_app() { shell am start -n "$1/$1.MainActivity" "${@:2}" >/dev/null; }

open_reels_app() { shell am start -n "$REELS/$REELS_CODE.MainActivity" >/dev/null; }

open_viewer() { shell am start -n "$REELS/$REELS_CODE.ViewerActivity" --es viewer "$1" >/dev/null; }

feed_is_open() { [[ $(front) == *"$REELS_CODE.MainActivity"* ]]; }

# The activity in front, as in "u0 com.example/.MainActivity t12".
front() {
  local all
  all=$(shell dumpsys activity activities)
  grep -m1 -E 'topResumedActivity|mResumedActivity|ResumedActivity:' <<<"$all" || true
}

# The activity in use of every task. In a split screen that is one for each half.
in_use() {
  local all
  all=$(shell dumpsys activity activities)
  grep -oE 'ResumedActivity[=:].*' <<<"$all" | sort -u || true
}

is_in_front() { [[ $(front) == *" $1/"* ]]; }

window_list() { shell dumpsys window windows; }

# Everything that can be read on the screen. Android stops the guard for a moment for this, so only use it at the end.
on_screen() {
  shell uiautomator dump /data/local/tmp/screen.xml >/dev/null 2>&1
  shell cat /data/local/tmp/screen.xml | grep -oE '(text|content-desc|resource-id|package)="[^"]+"' | sort | uniq -c | head -60
  window_list | grep -E '^ *Window #' | head -20
}

# Only the lines of the list itself. Further down Android also names windows that are gone already.
cover_is_up() { window_list | grep -E '^ *Window #.* EnoughCover\}' >/dev/null; }

is_floating() {
  local all
  all=$(shell dumpsys activity activities)
  grep -A12 'mode=pinned\|windowingMode=pinned' <<<"$all" | grep "$1/" >/dev/null
}

android_version() { shell getprop ro.build.version.sdk; }
