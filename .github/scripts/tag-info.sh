#!/bin/bash
# Prints folder=, version= and kind= (mod, example, tool) for a release tag like "quick-loot-1.0.3".
set -euo pipefail
TAG="$1"
VERSION="${TAG##*-}"
FOLDER="${TAG%-*}"
if [ ! -d "$FOLDER" ]; then echo "No folder '$FOLDER' for $TAG" >&2; exit 1; fi
case "$FOLDER" in
  example-dungeon) KIND=example ;;
  updater|mrpack-maker) KIND=tool ;;
  *) KIND=mod ;;
esac
echo "folder=$FOLDER"
echo "version=$VERSION"
echo "kind=$KIND"
