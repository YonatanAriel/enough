#!/usr/bin/env bash
# run-tests.sh APK_FOLDER [PATTERN]   Runs every test in tests/, or only those whose name matches, such as "40|90".
set -uo pipefail
here=$(cd "$(dirname "$0")" && pwd)
source "$here/lib/check.sh"
source "$here/lib/device.sh"
source "$here/lib/guard.sh"

bash "$here/setup.sh" "$1" || exit 1
only=${2:-}
export APKS=$1
failed=()
ran=0

has_crashed() { adb logcat -d -b crash </dev/null | grep -E "enough\.app" >/dev/null; }

has_caught_failure() { adb logcat -d -b main -s Guard:E </dev/null | grep ' failed' >/dev/null; }

for test in "$here"/tests/*.sh; do
  name=$(basename "$test" .sh)
  [[ $name =~ $only ]] || continue
  ran=$((ran + 1))
  echo "== $name"
  go_home
  (no_rules)
  forget_log
  adb logcat -b crash -c </dev/null
  bash "$test"
  result=$?
  if ((result == 0)) && has_crashed; then echo "    failed: something crashed" >&2; result=1; fi
  if ((result == 0)) && has_caught_failure; then echo "    failed: the guard caught an error" >&2; result=1; fi

  case $result in
    0) echo "    passed" ;;
    "$SKIPPED") echo "::notice title=Skipped on Android $(android_version)::$name" ;;
    *)
      failed+=("$name")
      echo "::error title=Emulator test failed::$name"
      front
      in_front_log | tail -60
      guard_endings
      on_screen
      adb logcat -d -b crash </dev/null | tail -40
      ;;
  esac
done

if ((${#failed[@]})); then
  echo "failed: ${failed[*]}"
  exit 1
fi
if ((ran == 0)); then
  echo "::error title=No emulator test ran::Nothing matches '$only'"
  exit 1
fi
echo "all tests passed"
