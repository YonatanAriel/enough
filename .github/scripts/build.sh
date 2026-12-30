#!/usr/bin/env bash
# build.sh TASKS...   Runs Gradle, and on failure puts the reason where it can be read without opening the log.
set -uo pipefail
./gradlew "$@" 2>&1 | tee build.log && exit 0

reason=$(grep -E '^e: |error:|FAILED|Error at |Exception at |What went wrong|^> [^T]|AAPT' build.log | sed -n '1,60p' | sed 's/%/%25/g' |
  awk '{ printf "%s%%0A", $0 }')
echo "::error title=Build failed::$reason"
exit 1
