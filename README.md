# Dungeon crawler modpack

The mods, KubeJS dungeon files and template world made for a Forge 1.20.1 dungeon crawler modpack. Players start in a small
base in the void, step on a start pad and go down into a dungeon that builds itself as they explore, one floor
at a time, with a boss at the end of each floor.

**Downloads are under [Releases](../../releases).** Each mod has its own releases, tagged `<mod>-<version>`
(for example `endless-generation-1.6.1`).

## What's here

| Folder | What it is |
|---|---|
| [`endless-generation`](endless-generation) | The dungeon: a separate dimension that builds itself room by room as you explore, split into floors with a boss at the end of each. `/start-dungeon`, `/give-up`. |
| [`endless-generation-map`](endless-generation-map) | Add-on: a chunk-by-chunk map (M) and a minimap of your run, with the floor and depth. |
| [`endless-generation-mobinfo`](endless-generation-mobinfo) | Add-on: shows each dungeon mob's floor, and marks bosses, above its head. Needs [TES](https://modrinth.com/mod/tslatentitystatus). |
| [`example-dungeon`](example-dungeon) | KubeJS files (`kubejs/data`) with the dungeon's rooms, mobs and loot; the base template world; Starter Kit and TES configs. |
| [`optional-template-world`](optional-template-world) | Adds a "Template World" world type that copies a prepared world from a zip. |
| [`forced-template-world`](forced-template-world) | Every new world is a copy of a template world zip. |
| [`locked-blocks`](locked-blocks) | Players can't break or place blocks, apart from a configurable list. |
| [`sturdy-anvils`](sturdy-anvils) | Anvils never get damaged. The Everlasting Seal (nether star + gold ingot) makes gear unbreakable in an anvil. |
| [`dungeon-orbs`](dungeon-orbs) | Mobs killed in the dungeon sometimes drop orbs that float to you: health, mana or a short buff. |
| [`exact-spawn`](exact-spawn) | Players without a bed appear exactly at the world spawn, not on the roof above it. |
| [`mana-bar`](mana-bar) | A mana bar for every player, with attributes, `/mana` commands and an API for other mods. |
| [`mana-charms`](mana-charms) | Curios rings that use mana (dash, double jump, shockwave, seeker, bloodthirst, mending, ember, frost, vampire, thorns, last stand, bolt) and free passive charms (max mana, regen, glass, strength, vitality, guardian, marksman, berserker). Needs Mana Bar and Curios. |
| [`charm-leveling`](charm-leveling) | Mana Charms' rings and charms level up with Lukas' Weapon Leveling (kills and uses give XP; each level makes them 2% stronger, up to 50). Needs Mana Charms, Weapon Leveling and Curios. |
| [`max-enchanting`](max-enchanting) | Enchanting tables always go up to level 30, no bookshelves needed. |
| [`quick-loot`](quick-loot) | Shift + right-click a container to take everything in it (works with Lootr). |
| [`workbench-steps`](workbench-steps) | A step-by-step screen for Truly Modular's Modular Workbench (client-only). |
| [`dungeon-theme`](dungeon-theme) | Every menu in the game gets the dark dungeon look (client-only). |
| [`broken-weapon-icons`](broken-weapon-icons) | Broken weapons from Lukas' Weapon Leveling show the weapon with a crack, instead of a blank icon (client-only). |
| [`deep-pockets`](deep-pockets) | The main inventory becomes a big storage (512 per slot) in two parts: Safe, and Temporary for what you find in a dungeon run, locked until you go down to the next floor; die or give up and you keep half of it (tools keep half their durability). Safe items stay Safe when dropped or thrown, a strongbox in rest rooms makes the party's finds Safe, and both parts are always sorted. |
| [`dungeon-skills`](dungeon-skills) | Class skill trees (press K) on [Pufferfish's Skills](https://modrinth.com/mod/skills): a permanent Tank/Rogue and subclass pick with perks, and class and subclass trees that level up in each run and reset when it ends. Needs Pufferfish's Skills 0.19.2. |
| [`base-shop`](base-shop) | A shop counter at the base: buy dungeon materials, sell anything for half its price (scaled by durability, enchantments count), undo recent sales, `/balance`. Prices come from the real recipes, so no recipe makes money. |
| [`instant-stations`](instant-stations) | Furnaces, blast furnaces, smokers, brewing stands and campfires work like a crafting table: your own menu, everything done at once, leftover fuel kept in the block for you only. Several players can use one at once. Hoppers work too, done at once. |
| [`personal-workbench`](personal-workbench) | Truly Modular's workbench gets one item slot per player: everyone who opens a table works on their own item, which comes back when they close it. Several players can use one table at once. |

Every folder has its own README with the details. All of them are Forge 1.20.1 mods (or data for them).

## Playing together

Endless Generation has **parties**: `/party invite <player>`, then stand on the start pad together (everyone at once,
or half or more of the party for 30 seconds) to go into one shared dungeon (details in the [Endless Generation README](endless-generation/README.md#parties-co-op)). To play
with friends without a server, add **[e4mc](https://modrinth.com/mod/e4mc)** (Forge 1.20.1) to the modpack: open your
world to LAN (Esc, Open to LAN) and e4mc gives it an address your friends can paste into Multiplayer, Direct
Connection, from anywhere. Everyone needs the same modpack.

## Building a mod

Each mod folder is its own Gradle project. In that folder:

```bash
./gradlew build
```

The jar is written to `build/libs/`. Java 17 is needed.

## License

MIT, see [LICENSE](LICENSE).

## Updating the custom mods

The mod updater ([`updater/update_custom_mods.py`](updater/update_custom_mods.py)) updates this repo's mods in a
modpack. Get it from the latest **Mod Updater** release, put it in the instance's root folder (next to `mods`) and run
it with the game closed:

- Windows: `update_custom_mods.exe`. Double-clicking it opens a terminal window and runs it; it waits for Enter
  before closing. From a terminal it prints there.
- Linux: `update_custom_mods` (built on Ubuntu 24.04, so it runs on Linux Mint 22 and similar). Mark it runnable
  once with `chmod +x update_custom_mods`, then run `./update_custom_mods` in a terminal in that folder.
- Anywhere with Python 3: `python update_custom_mods.py`.

It asks `(y/N)` before every change (Enter means no), so nothing is replaced unless you say yes:

- **Mods**: for each custom mod jar in `mods/` with a newer release, it asks, downloads the new jar, then deletes the
  old one. Custom mods that have a release but aren't installed are listed, and it asks before installing each one.
  It never touches other mods.
- **Example dungeon files**, each put in its place:
  - the KubeJS files are unzipped into the instance folder (`kubejs/...`). If a new version no longer has a file,
    the old copy is deleted, but only files the updater put there itself; your own KubeJS scripts are never touched.
    The dungeon's own files are overwritten, so edits to them are lost on update.
  - the base template world replaces `config/forcedtemplateworld.zip` (worlds you've already made aren't touched).
  - the configs (Starter Kit kit, TES settings) are unzipped into `config/`; files it replaces are kept as `.bak`.
- **Tools**: a newer Mod Updater replaces this one (it's used from the next run; the old copy is moved aside as
  `.old` and deleted then). The mrpack maker is saved next to the updater.
- What it installed is recorded in `dungeon-updater.json` in the instance folder, so it only asks again when
  something newer is out. A release whose file is the same as the one you have doesn't count as newer.
- `--check` only lists what's out of date or missing, and changes nothing. `--yes` answers yes to everything.
- Releases named `updater-<version>` build the Windows exe and the Linux program; the version must match
  `__version__` in the script.

## Turning the modpack into a .mrpack (Modrinth)

The mrpack maker ([`mrpack-maker/mrpack_maker.py`](mrpack-maker/mrpack_maker.py)) turns a zip of the modpack's game
folder (the folder with `mods/` and `config/` in it) into a Modrinth `.mrpack`, for the Modrinth App or for
publishing on modrinth.com. Get it from the latest **mrpack maker** release:

- Linux: `mrpack_maker` (built on Ubuntu 24.04, so it runs on Linux Mint 22 and similar). Mark it runnable once with
  `chmod +x mrpack_maker`, then run `./mrpack_maker MyPack.zip`.
- Windows: `mrpack_maker.exe MyPack.zip`, or double-click it and paste the zip's path.
- Anywhere with Python 3: `python mrpack_maker.py MyPack.zip`.

It lists every file that will go into the pack (logs, crash reports and launcher caches are skipped automatically)
and asks for the paths of anything to leave out: one per line, a folder leaves out everything in it,
`more <folder>` shows a whole folder, and Enter finishes. Then it asks for the pack's name and version and writes
`<name>-<version>.mrpack` next to the zip. Mods that are on Modrinth become downloads (keeping the pack small);
everything else is packed inside. `--yes` skips the questions.
