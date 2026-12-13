# Dungeon Skills

Class skill trees for [Endless Generation](../endless-generation) runs, built on
[Pufferfish's Skills](https://modrinth.com/mod/skills). Forge 1.20.1.

**Needs:** Pufferfish's Skills 0.19.2 (Forge 1.20.1) and Endless Generation 1.10.0 or later. The trees themselves are
data: the example dungeon has them (see below).

## Playing

Press **K** to open your skills.

### Permanent tree (never resets)

- You start with **2 points**: pick a **class** and a **subclass** before your first run. You can't start a run (or be
  brought into a party's run) until you have both: "Pick your class and subclass first: press K".
- **Class:** **Tank** (heavy and slow) or **Rogue** (light and fast). Taking one locks the other.
- **Subclass:** one of three, and taking one locks the other two.
  - Tank: **Bulwark**, **Archer** or **Wizard**.
  - Rogue: **Shadow**, **Archer** or **Wizard**.
  - Archer and Wizard are the same tree whichever class you are.
- **Starting gear** with the example dungeon's trees: picking a class or subclass hands over its gear.
  - Tank: an iron longsword, in hotbar slot 1. Rogue: an iron knife (Truly Modular dagger), in slot 1.
  - Bulwark: a shield in the off hand. Archer: a bow in slot 2 and 32 arrows. Shadow: a Dash Ring.
    Wizard: a Shockwave Ring. Rings are put straight on, in a free ring slot.
  - If the slot is taken the item goes into your inventory. Picking again after a `/respec` gives the gear again.
- **More points:** 1 for each floor boss you beat on a floor deeper than any you'd cleared before.
- **Perks** to spend them on:
  - Vitality: +1 heart a rank
  - Quick Study: +10% XP on your run trees a rank
  - Head Start: a free class point at the start of every run, a rank
- **`/respec`** at the base costs **16 emeralds** (from your hotbar or offhand first, then from Deep Pockets Safe storage if you have Deep Pockets 1.2.0 or newer;
  `respecCost` in the server config).
  It refunds every permanent point, so you can pick again.

### Run trees (reset when your run ends)

Only your own class and subclass trees show up, and only while you're in a run (at the base the skills screen shows
just the permanent tree). They start at level 0 every run. They go back to 0 when the run ends
for you: giving up, being kicked, leaving the party or the dungeon, or dying with no one left in the run (they clear
when you respawn at the base, or when you next log in if the run ended while you were away). Dying in co-op while the
others carry on doesn't reset them.

| Tree | Levels up from |
|---|---|
| Tank, Rogue | Killing dungeon mobs: XP = the mob's max health; a floor boss counts 10×. In a party, everyone still in the run gets the full XP for each kill. |
| Bulwark, Shadow | Melee damage you deal (damage past the mob's remaining health doesn't count) |
| Archer | Ranged damage you deal (arrows, tridents, anything you shoot or throw) |
| Wizard | Damage from your rings and charms (Mana Charms) |

Nothing levels up outside a run.

Some skills only work with certain weapons in your main hand, such as "+10% attack damage with a greatsword,
zweihänder or longsword" (Truly Modular blades) or "+5% arrow damage with a bow".

## Changing the trees

The trees are in the example dungeon's `kubejs/data/dungeonskills/puffish_skills/`, as Pufferfish's Skills JSON
(`config.json`, then `categories/<tree>/category.json`, `definitions.json`, `skills.json`, `connections.json` and
`experience.json`). They're written by `example-dungeon/tools/make_skills.py`. Edit the tables at the top of that script
and run it (`python3 make_skills.py`), or edit the JSON by hand. Then type `/reload` in game.

The tree ids the mod relies on:
- `dungeonskills:permanent`, `tank`, `rogue`, `bulwark`, `shadow`, `archer` and `wizard`
- on the permanent tree, the skills `tank`, `rogue`, `tank_bulwark`, `tank_archer`, `tank_wizard`, `rogue_shadow`,
  `rogue_archer` and `rogue_wizard`

Everything else (perks, ranks, numbers, layout) is free to change.

### Rewards this mod adds

These go in `definitions.json`, next to Pufferfish's own (`puffish_skills:attribute` and so on).

- **`dungeonskills:weapon_attribute`**: an attribute bonus only while one of some weapons is in the main hand. A
  weapon is a Truly Modular module name (`greatsword` or `blade_greatsword`) or an item tag (`#forge:tools/bows`).
  `operation` is `addition`, `multiply_base` or `multiply_total`. Use `multiply_total` for "+X% attack damage":
  `multiply_base` only scales the bare-handed base.
  ```json
  {"type": "dungeonskills:weapon_attribute",
   "data": {"weapons": ["greatsword", "zweiheander"], "attribute": "minecraft:generic.attack_damage",
            "amount": 0.1, "operation": "multiply_total"}}
  ```
- **`dungeonskills:projectile_damage`**: more damage for arrows shot while one of some weapons is in either hand
  (arrows ignore attack damage, so bow skills need this one). `weapons` works as above.
  ```json
  {"type": "dungeonskills:projectile_damage", "data": {"weapons": ["#forge:tools/bows"], "percent": 5}}
  ```
- **`dungeonskills:give_item`**: hands over an item when the skill is picked (not again on join or `/reload`).
  `slot` is `hotbar.0`-`hotbar.8`, `offhand` or `curios:<slot>` (worn, like `curios:ring`); a taken slot sends it to
  the inventory. `miapi_modules` is a Truly Modular module tree (the format of its `modular_converter` files), `nbt`
  is SNBT for any other item, and `fallback` is given instead when `item` isn't installed.
  ```json
  {"type": "dungeonskills:give_item",
   "data": {"item": "miapi:modular_dagger", "slot": "hotbar.0", "fallback": "minecraft:iron_sword",
            "miapi_modules": {"module": "handle_short", "moduleData": {"properties": "{\"material\": \"wood\"}"},
                              "subModules": {"0": {"module": "blade_dagger", "...": "..."}}}}}
  ```
- **`dungeonskills:xp_bonus`**: `{"percent": 10}`, more XP on the run trees.
- **`dungeonskills:run_start_points`**: `{"points": 1}`, free points on your class tree at the start of every run.

Each of these counts once for every unlocked skill that uses the definition, so ranks of the same definition add up.

## Building

`./gradlew build` (Java 17). `./gradlew test` runs the rule tests (picks, XP, floor points, weapon matching).
