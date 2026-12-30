#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$ROOT/scripts/lib/common.sh"

TMP=$(mktemp -d "${TMPDIR:-/tmp}/mp-release-retention.XXXXXX")
cleanup() { rm -rf "$TMP"; }
trap cleanup EXIT

mkdir -p "$TMP/releases/0.1.0" "$TMP/releases/0.2.0" \
         "$TMP/releases/0.3.0" "$TMP/releases/0.4.0"
# Make the intended recency explicit; lexicographic order would be the same
# here, so also make a replay-named older directory below.
touch -t 202601010101 "$TMP/releases/0.1.0"
touch -t 202601010102 "$TMP/releases/0.2.0"
touch -t 202601010103 "$TMP/releases/0.3.0"
touch -t 202601010104 "$TMP/releases/0.4.0"
mkdir -p "$TMP/releases/0.4.0-20251231-replay"
touch -t 202512310101 "$TMP/releases/0.4.0-20251231-replay"
ln -s releases/0.4.0 "$TMP/current"

prune_releases "$TMP" 3

for keep in 0.2.0 0.3.0 0.4.0; do
  [ -d "$TMP/releases/$keep" ] || {
    echo "FAIL: recent release was deleted: $keep" >&2
    exit 1
  }
done
for gone in 0.1.0 0.4.0-20251231-replay; do
  if [ -e "$TMP/releases/$gone" ]; then
    echo "FAIL: old release was not pruned: $gone" >&2
    exit 1
  fi
done
echo "PASS: upgrade retention keeps current plus the two newest releases"
