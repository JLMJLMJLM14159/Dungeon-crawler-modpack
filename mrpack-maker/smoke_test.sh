#!/bin/bash
# Runs the built mrpack maker on a small fake modpack zip and checks the .mrpack it writes.
# Usage: smoke_test.sh <built program>
set -euo pipefail
TEST=$(mktemp -d)
python - "$TEST" <<'PY'
import sys, zipfile
with zipfile.ZipFile(sys.argv[1] + "/Pack.zip", "w") as z:
    z.writestr("Pack/mods/own-mod.jar", b"not on modrinth")
    z.writestr("Pack/config/a.toml", "a = 1\n")
    z.writestr("Pack/logs/latest.log", "log\n")
PY
"$1" "$TEST/Pack.zip" --yes
python - "$TEST/Pack-1.0.0.mrpack" <<'PY'
import json, sys, zipfile
z = zipfile.ZipFile(sys.argv[1])
names = set(z.namelist())
assert "modrinth.index.json" in names, names
assert "overrides/mods/own-mod.jar" in names, names
assert "overrides/config/a.toml" in names, names
assert not any("logs/" in n for n in names), names
index = json.loads(z.read("modrinth.index.json"))
assert index["dependencies"] == {"minecraft": "1.20.1", "forge": "47.4.29"}, index
print("Smoke test OK:", sorted(names))
PY
