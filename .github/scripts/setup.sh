#!/usr/bin/env bash
# setup.sh APK_FOLDER   Installs the app and the stand-ins, and gives the permissions the owner would give by hand.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
source "$here/lib/check.sh"
source "$here/lib/device.sh"
source "$here/lib/guard.sh"

only_on_emulator
wait_for_phone
adb logcat -G 16M
while IFS= read -r apk; do
  echo "installing ${apk##*/}"
  adb install -r -t "$apk" </dev/null >/dev/null
done < <(find "$1" -name '*-debug.apk' | sort)

for animation in window_animation_scale transition_animation_scale animator_duration_scale; do
  shell settings put global "$animation" 1
done
shell svc power stayon true
shell wm dismiss-keyguard

be_talkative
shell appops set "$APP" GET_USAGE_STATS allow
if (($(android_version) >= 33)); then
  shell pm grant "$APP" android.permission.POST_NOTIFICATIONS
fi

# Android forgets a service that is switched on before its app was opened once.
shell am start -n "$APP/$APP.ui.MainActivity" >/dev/null
sleep 3
for attempt in 1 2 3; do
  switch_on
  if wait_until 20 is_bound; then
    go_home
    echo "the guard runs (attempt $attempt)"
    exit 0
  fi
done
fail "the guard doesn't start"
