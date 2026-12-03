#!/usr/bin/env bash
set -euo pipefail
# Pin reviewed upstream release; do not execute upstream Gradle/build scripts.
rev=041488b36c761ff2dd0fd71c1538b646364223ea
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
git -C "$tmp" init -q
git -C "$tmp" fetch --no-tags --depth=1 https://github.com/abrensch/brouter.git "$rev"
git -C "$tmp" checkout -q --detach FETCH_HEAD
test "$(git -C "$tmp" rev-parse HEAD)" = "$rev"
mkdir -p "$tmp/classes" app/libs app/src/main/assets/brouter
find "$tmp"/brouter-{core,mapaccess,util,codec,expressions}/src/main/java -name '*.java' -print > "$tmp/sources"
javac --release 11 -encoding UTF-8 -d "$tmp/classes" @"$tmp/sources"
cp "$tmp/LICENSE" "$tmp/classes/BROUTER-LICENSE.txt"
jar --create --file app/libs/brouter-core-pinned.jar -C "$tmp/classes" .
cp "$tmp/misc/profiles2/car-vario.brf" "$tmp/misc/profiles2/lookups.dat" "$tmp/LICENSE" app/src/main/assets/brouter/
