#!/usr/bin/env bash
set -euo pipefail
lib=${1:?Supply the path to Paper 1.21.11 libraries}
cp=$(find "$lib" -name '*.jar'|paste -sd :)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
javac --release 21 -proc:none -encoding UTF-8 -cp "$cp" -d "$work" src/winter/*.java
javac --release 21 -proc:none -encoding UTF-8 -cp "$work" -d "$work/test" test/Check.java
java -ea -cp "$work:$work/test" winter.Check
mkdir -p dist
jar --create --date=2026-12-21T00:00:00Z --file dist/WinterBreak26.jar plugin.yml config.yml -C "$work" winter
