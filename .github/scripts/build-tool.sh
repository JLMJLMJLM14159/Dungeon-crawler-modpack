#!/bin/bash
# Builds one of the Python tools (updater/, mrpack-maker/) into a single program with PyInstaller, then runs the
# tool's own smoke_test.sh on it. On Windows the program is <name>.exe, elsewhere just <name>.
# Usage: build-tool.sh <folder> <version> <output folder>
set -euo pipefail
FOLDER="$1"
VERSION="$2"
mkdir -p "$3"
OUT=$(cd "$3" && pwd)

SCRIPT=$(ls "$FOLDER"/*.py | grep -v '/test_' | head -n 1)
NAME=$(basename "$SCRIPT" .py)
SCRIPT_VERSION=$(python -c "import ast,sys; t=ast.parse(open(sys.argv[1]).read()); print(next(n.value.value for n in t.body if isinstance(n, ast.Assign) and getattr(n.targets[0], 'id', '') == '__version__'))" "$SCRIPT")
if [ "$SCRIPT_VERSION" != "$VERSION" ]; then
  echo "Version $VERSION doesn't match __version__ $SCRIPT_VERSION in $SCRIPT"; exit 1
fi

if ls "$FOLDER"/test_*.py > /dev/null 2>&1; then
  (cd "$FOLDER" && python -m unittest -v)
fi

python -m pip install --quiet pyinstaller
# --console: double-clicking it opens a terminal window; run from a terminal, it uses that one.
python -m PyInstaller --onefile --console --name "$NAME" --distpath "$OUT" --workpath "$RUNNER_TEMP/pyi-$NAME" \
  --specpath "$RUNNER_TEMP/pyi-$NAME" "$SCRIPT"

BIN="$OUT/$NAME"
if [ -f "$BIN.exe" ]; then BIN="$BIN.exe"; fi
bash "$FOLDER/smoke_test.sh" "$BIN"
