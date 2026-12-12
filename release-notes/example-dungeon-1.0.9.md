# Example dungeon 1.0.9

The dungeon is now **KubeJS files** instead of a datapack.

- New download: `example-dungeon-kubejs.zip`. Unzip it into the instance folder (next to `mods` and `config`); the files go into `kubejs/data/`, which KubeJS loads in every world. Needs KubeJS (Forge 1.20.1).
- `eg_example_dungeon.zip` (the datapack) is gone. The rooms, loot, mob drops, mine processor list and Locked Blocks tag are the same files, just moved.
- `forcedtemplateworld.zip` no longer has `datapacks/eg_example_dungeon` inside, so the dungeon isn't loaded twice. If you have an old world with that datapack in it, delete it from the world's `datapacks` folder.
