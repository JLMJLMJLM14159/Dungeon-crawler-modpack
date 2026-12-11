# Mod Updater 1.1.0
Updates the modpack's custom mods (Endless Generation, Mana Charms, Quick Loot, ...) from these releases.

**Download:** `update_custom_mods.exe` for Windows, or `update_custom_mods.py` if you have Python 3.

**How to use:** put it in your modpack's root folder (the one with the `mods` folder in it) and run it with the game closed.
- Double-click the exe: a terminal window opens, it runs, and it waits for Enter before closing.
- From a terminal: `update_custom_mods.exe` (add `--check` to only list what's out of date or missing).

**What it does:**
- Out-of-date custom mods are downloaded and the old jar is deleted.
- Custom mods you don't have are listed, and it asks before installing each one ("Mod X is not installed, do you want to install it? (y/N)").
- Other mods are never touched.

Windows may show a SmartScreen warning the first time because the exe isn't signed: click **More info → Run anyway**.
