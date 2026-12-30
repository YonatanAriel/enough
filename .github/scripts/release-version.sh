#!/usr/bin/env bash
# release-version.sh   Prints the version to release: the typed one, or else the one in the tag.
# Phones refuse an update whose number isn't higher, so it has to be higher than every release before.
set -euo pipefail

stop() {
  echo "::error title=No release::$*" >&2
  exit 1
}

version=${TYPED_VERSION:-${GITHUB_REF_NAME#v}}
part='(0|[1-9][0-9]{0,2})'
[[ $version =~ ^$part\.$part\.$part$ ]] || stop "The version must look like 1.4.2"

released=$(gh release list --limit 1000 --json tagName --jq '.[].tagName')
latest=$(sed -nE 's/^v([0-9]+\.[0-9]+\.[0-9]+)$/\1/p' <<<"$released" | sort -V | tail -n 1)
highest=$(printf '%s\n' "${latest:-0.0.1}" "$version" | sort -V | tail -n 1)
[[ $version == "$highest" && $version != "${latest:-0.0.1}" ]] || stop "$version isn't higher than ${latest:-0.0.1}"
echo "$version"
