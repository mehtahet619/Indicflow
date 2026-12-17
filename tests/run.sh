#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TEMP=$(mktemp -d); trap 'rm -rf "$TEMP"' EXIT
javac -encoding UTF-8 -d "$TEMP" app/src/main/java/fit/indicflow/keyboard/{FlowText,Romanizer}.java tests/FlowTextTest.java
java -cp "$TEMP" fit.indicflow.keyboard.FlowTextTest
