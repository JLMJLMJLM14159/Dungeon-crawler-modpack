# mrpack maker: design

## Why

The user zipped their modpack's game folder by hand and wants it in Modrinth: to play with friends in the Modrinth App,
and to publish it on modrinth.com. Both need a `.mrpack`. The user decides which mods may be bundled, so the app doesn't
police that.

## What it does

1. **Input.** It takes a `.zip` (or a folder) as a command-line argument. When there's none (double-clicked), it asks
   for the path. The game folder is the first folder, from the top down, that contains `mods/`.
2. **Skips launcher junk automatically**, and lists what it skipped at the top:
   - `logs/`, `crash-reports/`, `.cache/`, `downloads/`
   - `usercache.json`, `usernamecache.json`, `launcher_*`, `.DS_Store`, `Thumbs.db`
3. **Prints everything else as a tree.** Folders are shown with their file count. Folders with more than 20 files show
   their first 20, then `… N more (type "more <folder>")`.
4. **Asks for paths to leave out**, one per line, and an empty line ends the list. A folder path drops everything under
   it. `more <folder>` prints the whole folder. Unknown paths get "not found, try again".
5. **Asks for details.** It reprints the final list and asks for:
   - the pack name (default: the zip's name)
   - the version (default 1.0.0)
   - then a Y/N confirmation
6. **Finds mods on Modrinth.** Every `mods/*.jar` is hashed (sha1 + sha512) and looked up with one
   `POST https://api.modrinth.com/v2/version_files` call (algorithm sha1). A jar found there becomes a download in
   `modrinth.index.json`: its path, both hashes, the primary file URL on `cdn.modrinth.com`, its size, and
   `env {client: required, server: required}`. Everything not found, and every non-mod file, goes in `overrides/`.
   Requests send the User-Agent `mrpack-maker/<version>` (generic, no user details).
7. **Writes `<name>-<version>.mrpack`** next to the input:
   - index `formatVersion 1`, `game "minecraft"`, `versionId` = version, `name`
   - `dependencies`: `minecraft 1.20.1`, `forge 47.4.29`. These are read from the pack when possible; otherwise these defaults.
   - The summary says how many mods are downloaded from Modrinth and which are bundled.
8. **Offline / API down:** it warns, and every mod goes into `overrides/`. The pack still works, just bigger.

## Approaches

1. **Python script, frozen with PyInstaller like the mod updater (picked).** It fits the print-and-ask terminal flow and
   reuses the updater's release workflow.
2. **A Java jar.** Needs a separate Java install to double-click, and the terminal interaction is clunkier.
3. **A web page.** Fragile with large zips, and doesn't fit print-and-ask.

## Builds and release

- **Folder** `mrpack-maker/` in the modpack repo, with `__version__ = "1.0.0"`, tag `mrpack-maker-1.0.0`.
- **Builds:** a Linux executable built on `ubuntu-24.04` (the user's Mint is based on it), and a Windows `.exe`
  (builder's call, for friends on Windows), plus the `.py`.
- **Smoke test:** build a tiny zip with `mods/` and `config/`, then run it non-interactively (`--yes`, piped input), and
  check the `.mrpack` holds `modrinth.index.json` and `overrides/`.
- Only standard-library Python, so the builds stay simple.
- README section and download page card, like the updater.

## Non-goals

- Checking mod licences or redistribution rights (the user handles that).
- Importing CurseForge `manifest.json` packs.
- A graphical window.
