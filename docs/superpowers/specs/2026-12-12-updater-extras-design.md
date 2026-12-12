# Mod Updater 1.2.0: non-mod downloads — design

Approved by the user on 2026-12-12 ("put [them] in their place but also ask before installing anything").

## Intent
One program keeps the whole instance current, not just the mod jars, and never changes anything
without asking.

## Goals
- A record file, `dungeon-updater.json`, in the instance folder (the folder that holds `mods`):
  for each non-mod download, the version installed and the date; for the KubeJS files, the list of
  files it unzipped.
- Each run compares the record with the newest GitHub release and asks `(y/N)` before each install
  or replacement, then puts it in place:

| Download | Where it goes |
|---|---|
| `example-dungeon-kubejs.zip` | unzipped into the instance folder; files from the previous version that the new one no longer has are deleted (only files in the record's list) |
| `forcedtemplateworld.zip` | replaces `config/forcedtemplateworld.zip` |
| `example-dungeon-configs.zip` | unzipped into `config/`; each file it would overwrite is copied to `<file>.bak` first; the question warns that it replaces those config files |
| the updater itself | newer version saved next to the running one as `update_custom_mods-<version>[.exe]` (a running program can't replace itself); it says to swap them |
| `mrpack_maker` | saved next to the updater |

- Windows exe gets `.exe` downloads, the Linux program the Linux ones, the script the `.py` ones.
- **Mod updates ask too** (my call, from "ask before installing anything"): out-of-date mods are
  replaced only after a yes, like missing mods already are. `--yes` answers yes to everything,
  for people who want the old automatic behaviour.
- `--check` lists all of it and changes nothing. With no terminal to ask in, nothing is installed.
- No record yet (first run): everything counts as not installed and is asked about once.

## Non-goals / anti-goals
- Never writes outside the instance folder; never follows `..` or absolute paths from a zip.
- Never deletes a file it didn't put there itself. Worlds and the user's own KubeJS scripts untouched.

## Approaches
1. **Put each file in its place, asking first (picked by the user).**
2. Only download zips into a folder for the user to sort out — safer but leaves the work to them.

## Left to the builder
Release-asset matching by name, record format details, message wording. Version 1.2.0 of the updater.
