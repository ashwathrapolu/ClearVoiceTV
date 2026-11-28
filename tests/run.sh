#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/com/clearvoice/tv/Profile.java tests/ProfileTest.java
java -cp "$out" com.clearvoice.tv.ProfileTest
