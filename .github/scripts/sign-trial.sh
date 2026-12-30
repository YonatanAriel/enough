#!/usr/bin/env bash
# sign-trial.sh UNSIGNED_APK SIGNED_APK
# Signs a release build with this computer's debug key, so that it can be tried out. Real releases: sign-release.sh.
set -euo pipefail

# shellcheck disable=SC2012  # these folders are named after versions, such as 36.0.0
tools=$(ls -d "${ANDROID_HOME:?is not set}"/build-tools/[0-9]* | sort -V | tail -n 1)
"$tools/zipalign" -f -P 16 4 "$1" "$2"
# Everybody's debug key has this password. It protects nothing.
"$tools/apksigner" sign --ks "$HOME/.android/debug.keystore" --ks-pass pass:android "$2"
