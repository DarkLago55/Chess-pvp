#!/usr/bin/env bash
# Compiles com.chesspvp.core (pure Java, no Minecraft) and runs the logic tests. Needs JDK 21 or newer.
set -euo pipefail
cd "$(dirname "$0")"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
javac -d "$OUT" ../src/main/java/com/chesspvp/core/*.java LogicTests.java
java -cp "$OUT" LogicTests
