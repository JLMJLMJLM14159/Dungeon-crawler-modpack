# mrpack maker 1.0.0

Turns a zip of your modpack's game folder (the one with `mods/` and `config/`) into a Modrinth `.mrpack`.

- Lists everything that will go into the pack and asks which paths to leave out (logs, crash reports and launcher
  caches are skipped automatically).
- Mods that are on Modrinth become downloads; everything else (your own mods, configs, datapacks) is packed inside.
- Minecraft 1.20.1, Forge 47.4.29.

Downloads: `mrpack_maker` for Linux (built on Ubuntu 24.04: run `chmod +x mrpack_maker` once, then
`./mrpack_maker MyPack.zip`), `mrpack_maker.exe` for Windows, or `mrpack_maker.py` for any system with Python 3.
