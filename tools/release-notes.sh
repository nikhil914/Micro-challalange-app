#!/usr/bin/env bash
# Pulls one version's section out of CHANGELOG.md for the Release workflow.
# Usage: tools/release-notes.sh <version> <out-dir>
# Writes <out-dir>/release-notes.md (GitHub release) and
# <out-dir>/whatsnew/whatsnew-en-US (Play "What's new", 500 characters at most).
set -euo pipefail

version="${1:?version}"
out="${2:?out dir}"
changelog="$(dirname "$0")/../CHANGELOG.md"

notes="$(awk -v v="## $version" '
  $0 == v { on = 1; next }
  on && /^## / { exit }
  on { print }
' "$changelog" | sed '/./,$!d' | sed -e :a -e '/^\n*$/{$d;N;ba' -e '}')"

if [ -z "$notes" ]; then
  echo "::error::CHANGELOG.md has no \"## $version\" section. Add the player-facing changes first."
  exit 1
fi

mkdir -p "$out/whatsnew"
printf '%s\n' "$notes" > "$out/release-notes.md"
printf '%s' "$notes" | sed 's/^- /• /' > "$out/whatsnew/whatsnew-en-US"

chars=$(wc -m < "$out/whatsnew/whatsnew-en-US")
if [ "$chars" -gt 500 ]; then
  echo "::error::Release notes for $version are $chars characters; Play allows 500. Shorten the CHANGELOG.md section."
  exit 1
fi
echo "Release notes for $version: $chars of 500 characters"
