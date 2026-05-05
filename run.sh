#!/usr/bin/env bash
# Compile + run the Snake King game (Linux / macOS).
# Requires JDK 17 or newer (uses switch expressions and text blocks).

set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
SRC="$ROOT/src"
OUT="$ROOT/out"

mkdir -p "$OUT"

echo ">>> Compiling..."
find "$SRC" -name "*.java" -print0 | xargs -0 javac -d "$OUT"

echo ">>> Copying resources..."
mkdir -p "$OUT/resources"
cp -R "$SRC/resources/." "$OUT/resources/"

echo ">>> Launching..."
java -cp "$OUT" main.Main
