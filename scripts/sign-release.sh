#!/usr/bin/env bash
# sign-release.sh UNSIGNED_APK SIGNED_APK
# Signs a release with the key in ENOUGH_KEYSTORE, whose password is in ENOUGH_KEYSTORE_PASSWORD, and prints whose
# signature it carries. Without a usable key it stops, so nothing is ever signed with another one instead.
set -euo pipefail

stop() {
  echo "Not signed: $*" >&2
  exit 1
}

[[ $# == 2 ]] || stop "usage: sign-release.sh UNSIGNED_APK SIGNED_APK"
unsigned=$1 signed=$2
[[ -n ${ENOUGH_KEYSTORE:-} ]] || stop "ENOUGH_KEYSTORE isn't set"
[[ -s $ENOUGH_KEYSTORE ]] || stop "there is no key in $ENOUGH_KEYSTORE"
[[ -n ${ENOUGH_KEYSTORE_PASSWORD:-} ]] || stop "ENOUGH_KEYSTORE_PASSWORD isn't set"
[[ -f $unsigned ]] || stop "there is no APK in $unsigned"

# shellcheck disable=SC2012  # these folders are named after versions, such as 36.0.0
tools=$(ls -d "${ANDROID_HOME:?is not set}"/build-tools/[0-9]* | sort -V | tail -n 1)

"$tools/zipalign" -f -P 16 4 "$unsigned" "$signed"
# The password goes through the environment, because other programs can see what stands on a command line.
"$tools/apksigner" sign --ks "$ENOUGH_KEYSTORE" --ks-key-alias enough --ks-pass env:ENOUGH_KEYSTORE_PASSWORD "$signed"
"$tools/apksigner" verify --print-certs "$signed"
