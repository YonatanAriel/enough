#!/usr/bin/env bash
# make-signing-key.sh [FOLDER]   Makes the key that signs releases, and says where to put it.
# Run it once, on your own computer. The key stays outside the repository, in ~/enough-signing-key by default.
set -euo pipefail

stop() {
  echo "$*" >&2
  exit 1
}

# A Mac without Java has a `keytool` that only asks to install Java, but Android Studio brings its own.
find_keytool() {
  local studio="/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool"
  if keytool -help >/dev/null 2>&1; then
    echo keytool
  elif [[ -x $studio ]]; then
    echo "$studio"
  else
    stop "Install Android Studio or a JDK first: this needs its keytool."
  fi
}

umask 077
folder=${1:-$HOME/enough-signing-key}
key=$folder/enough.keystore
[[ ! -e $key ]] || stop "There is a key already: $key. A new one couldn't update the app, so nothing was changed."
tool=$(find_keytool)
mkdir -p "$folder"
if git -C "$folder" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  rmdir "$folder" 2>/dev/null || true
  stop "$folder is inside a git repository. Choose a folder outside, so that the key is never published."
fi

ENOUGH_KEYSTORE_PASSWORD=$(openssl rand -hex 24)
export ENOUGH_KEYSTORE_PASSWORD
"$tool" -genkeypair -keystore "$key" -storetype PKCS12 -storepass:env ENOUGH_KEYSTORE_PASSWORD \
  -alias enough -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=Enough" >/dev/null 2>&1 || stop "keytool failed."

cat <<TEXT

The key is in   $key
Its password is $ENOUGH_KEYSTORE_PASSWORD

1. Save the file and the password in your password manager now. The password is shown only this once.
   Without both, the app on your phone can never be updated again.

2. On GitHub, open Settings, Environments, release, and add two environment secrets:

   ENOUGH_KEYSTORE_PASSWORD   the password above
   ENOUGH_KEYSTORE_BASE64     the key as text. This command copies it on a Mac:

   base64 < "$key" | pbcopy

3. Copy something else afterwards, so that the key doesn't stay in the clipboard, and clear this window.
TEXT
