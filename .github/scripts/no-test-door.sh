#!/usr/bin/env bash
# no-test-door.sh APK_FOLDER   Fails when the receiver that loads rules for tests got into a release APK.
set -euo pipefail
for apk in "$1"/*.apk; do
  unzip -l "$apk" AndroidManifest.xml classes.dex >/dev/null
  # Names in the manifest may be stored with a zero byte after each letter.
  found=$(unzip -p "$apk" AndroidManifest.xml 'classes*.dex' | tr -d '\0' | grep -c RulesReceiver || true)
  if [[ $found != 0 ]]; then
    echo "::error title=Test door in the release::$apk"
    exit 1
  fi
  echo "${apk##*/}: no test door"
done
