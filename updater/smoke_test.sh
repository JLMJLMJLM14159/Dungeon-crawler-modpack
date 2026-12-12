#!/bin/bash
# Runs the built updater check-only in a fake modpack folder. Usage: smoke_test.sh <built program>
set -euo pipefail
TEST=$(mktemp -d)
mkdir -p "$TEST/mods"
cp "$1" "$TEST/"
"$TEST/$(basename "$1")" --check | tee "$TEST/out.txt"
grep -q "Mods folder:" "$TEST/out.txt"
grep -q "Example dungeon KubeJS files" "$TEST/out.txt"
