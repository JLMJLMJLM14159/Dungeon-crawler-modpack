# Mod Updater 1.2.0

The updater now keeps everything up to date, not just the mods, and **asks before every change**.

- **Asks first**: updating an installed mod now asks `(y/N)` too, like installing a new one. `--yes` answers yes to everything.
- **Example dungeon files**, put in their place when you say yes:
  - KubeJS files: unzipped into the instance folder; files a new version drops are removed (only ones the updater put there; your own scripts are never touched).
  - Base template world: replaces `config/forcedtemplateworld.zip`.
  - Configs (Starter Kit, TES): unzipped into `config/`, old files kept as `.bak`.
- **Tools**: a newer Mod Updater is saved next to this one (rename it to replace the old one); the mrpack maker is saved next to the updater.
- **`dungeon-updater.json`** in the instance folder records what's installed, so it only asks again when something newer is out.
- `--check` lists all of it and changes nothing.

Windows: `update_custom_mods.exe`. Linux (Ubuntu 24.04 / Mint 22): `update_custom_mods`. Python 3: `update_custom_mods.py`.
