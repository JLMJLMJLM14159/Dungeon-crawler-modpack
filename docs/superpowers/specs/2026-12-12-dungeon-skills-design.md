# Dungeon Skills: class trees with Pufferfish's Skills

## Why
Runs play the same whatever you've done before. Skill trees give each player a build (a heavy Tank or a fast Rogue,
fighting up close, with a bow or with magic). They also give a run its own progress, which resets when the run ends, and
a slower, permanent progress that carries across runs.

## Approaches considered
1. **Pufferfish's Skills plus a small add-on mod (chosen).** Pufferfish already has the skill screen (K), points,
   levels, mutually exclusive skills, attribute rewards and a public API. The trees are data files. The add-on adds only
   what Pufferfish can't do on its own: the dungeon rules, the extra XP sources and the weapon bonuses.
2. **Pufferfish's Skills driven by KubeJS scripts.** No new jar, but run-based resets, the start check and weapon checks
   every tick would be fragile scripts with no tests. Rejected.
3. **A skill mod written from scratch.** Full control, but it means rebuilding a screen and a save format that
   Pufferfish already has. Rejected.

## Decided with the user

### Permanent tree (never resets)
- Every player starts with **2 permanent points** (given once, on first join), enough to pick a class and a subclass
  before the first run.
- **Class: Tank or Rogue.** These are mutually exclusive: taking one locks the other.
- **Subclass: three choices, all mutually exclusive with each other:**
  - Tank: **Bulwark**, **Archer** or **Wizard**.
  - Rogue: **Shadow**, **Archer** or **Wizard**.
  - Taking a subclass needs its class first.
- **More permanent points:** 1 the first time you beat a floor's boss on a floor deeper than any you'd cleared before
  (your deepest floor is stored per player). In co-op, each member who reaches a new deepest floor gets the point.
- **Perks** to spend those points on (about 10 to 15 skills):
  - more max health (attribute reward)
  - faster temporary levelling (+10% XP per step)
  - a free class point at the start of every run
- **Respec:** `/respec` at the base (refused inside the dungeon) costs **16 emeralds** (a config value). It removes the
  emeralds and refunds every permanent point, so the class and subclass can be picked again. It's refused if you don't
  have enough emeralds: "Respec costs 16 emeralds".

### No class, no dungeon
- Anything that starts a run (`/start-dungeon`, or a party leader starting a run) is refused until a class and a
  subclass are picked. The message is "Pick your class and subclass first: press K".
- In co-op, every member must have picked. The leader sees "Not everyone has picked a class and subclass: Alex, Sam
  (press K)", and each player who hasn't picked sees the solo message.
- EG gets a cancellable "run about to start" event (`DungeonRunEvent.Starting`, carrying the players and a way to cancel
  with a message). This is a small EG update (1.10.0). The add-on listens for it.

### Temporary trees (reset every run)
- **The class tree** (Tank or Rogue) is levelled by killing dungeon mobs. XP = the mob's max health. A floor boss gives
  10 times its max health.
- **The subclass trees:**

  | Tree | Used by | XP from |
  |---|---|---|
  | Bulwark | Tank | melee damage dealt |
  | Shadow | Rogue | melee damage dealt |
  | **Archer** (one shared tree) | Tank or Rogue | ranged damage dealt (any projectile you shot) |
  | **Wizard** (one shared tree) | Tank or Rogue | damage from rings and charms (Mana Charms abilities, and damage whose direct source is a ring or charm) |

  Archer and Wizard are **one tree each**, shared by both classes (the user's choice). The Tank Archer and Rogue Archer
  skills on the permanent tree both unlock the same Archer tree.
- **Only your own trees exist for you.** A Tank Bulwark sees the Permanent, Tank and Bulwark trees, and nothing else.
  The other trees are locked categories, which Pufferfish hides entirely.
- **XP only counts in a dungeon run.** Kills and damage outside the dungeon give nothing.
- **Reset:** when your run ends (GAVE_UP, KICKED, LEFT_PARTY, LEFT_DUNGEON or RUN_OVER), your class and subclass trees
  go back to level 0 with no skills. Dying in co-op while the party carries on doesn't reset them; they reset when your
  run actually ends.
- **Co-op kill XP is shared:** every party member in the same dungeon gets the full class XP for a kill. Damage XP
  (subclass trees) goes only to the player who dealt the damage.
- **Size:** 15 to 20 skills per tree. The XP curve is tuned so a deep run fills about two thirds of a tree. "Deep" means
  about floor 10; the curve is in the tree's `experience.json` and can be tuned.

### Weapon bonuses
- A skill can give a bonus only while a certain weapon is in the main hand, for example "+10% attack damage while
  holding a Truly Modular greatsword or zweihänder".
- This is a new reward type from the add-on, `dungeonskills:weapon_attribute`:
  - `weapons`: Truly Modular blade modules (blade_dagger, greatsword, katana, longsword, rapier, scythe, sickle, spear,
    sword, throwing_knife, trident, zweiheander) and/or an item tag, for bows, crossbows and vanilla weapons
  - `attribute`, `amount`, `operation`: as in Pufferfish's own attribute reward
- The add-on checks the main-hand item when it changes. A temporary attribute modifier is added while the item matches
  and removed as soon as it doesn't. Nothing is saved.

## Where it lives
- **Dungeon Skills** (new mod, repo `dungeon-skills-1.20.1`; Forge 1.20.1, same build setup as the other mods). It
  depends on Pufferfish's Skills and EG. It provides:
  - the start check (listens to `DungeonRunEvent.Starting`)
  - unlocking the right temporary trees from the class and subclass picked
  - the reset at run end
  - the 2 starting points and the points for each new deepest floor
  - the XP sources `dungeonskills:dungeon_kill` and `dungeonskills:dungeon_damage` (melee, ranged or magic)
  - the rewards `dungeonskills:class`, `dungeonskills:weapon_attribute`, `dungeonskills:xp_bonus` and
    `dungeonskills:run_start_points`
  - the `/respec` command

  It contains no tree layouts.
- **EG 1.10.0:** adds the cancellable `DungeonRunEvent.Starting`.
- **Trees as data:** in the example dungeon, `kubejs/data/dungeonskills/puffish_skills/`:
  - `config.json`
  - `categories/{permanent,tank,rogue,bulwark,shadow,archer,wizard}/` holding `category.json`, `definitions.json`,
    `skills.json`, `connections.json` and `experience.json`

  They're edited as JSON, applied with `/reload` and shipped by the Mod Updater. Pufferfish's own
  `config/puffish_skills/` stays empty of categories, so it adds no trees of its own.
- **Modpack:** adds Pufferfish's Skills 0.19.2 (Forge 1.20.1) and Dungeon Skills. Each gets a README table row and
  release notes.

## How the permanent tree drives the rest
The permanent skills `tank`, `rogue`, `tank_bulwark`, `tank_archer`, `tank_wizard`, `rogue_shadow`, `rogue_archer` and
`rogue_wizard` each carry an add-on reward, `dungeonskills:class` with a value of `tank`, `rogue`, `bulwark`, `shadow`,
`archer` or `wizard`. Pufferfish calls rewards whenever skills change (unlock, respec, reload). The add-on works out
your class and subclass from them, then unlocks and locks the temporary categories to match. Mutual exclusivity uses
Pufferfish's "exclusive" connections between Tank and Rogue, and between the three subclasses under each class.

## Testing
- **Plain-Java core with JUnit tests:**
  - class and subclass from a set of picked skills
  - which trees are visible
  - the run-start check, including the co-op names list
  - the XP formula (normal mob, boss, the XP-bonus perk)
  - which run-end reasons reset the trees
  - weapon matching (each blade module, tag, mismatch, empty hand)
  - deepest-floor points (new deepest, repeat floor, co-op)
- **In game:**
  - A new player has 2 points. `/start-dungeon` is refused with the message, then allowed after picking Tank and
    Bulwark.
  - Rogue is locked once Tank is picked; Archer and Wizard are locked once Bulwark is picked.
  - Only Permanent, Tank and Bulwark are shown.
  - Kills in the dungeon level Tank; melee hits level Bulwark; nothing levels outside the dungeon.
  - Beating floor 1's boss gives a permanent point once; beating it again gives none.
  - Giving up resets Tank and Bulwark; the permanent tree is untouched.
  - Greatsword bonus: attack damage rises while it's held and drops when switching to a sword.
  - `/respec` with 16 emeralds refunds the points; without them it's refused; in the dungeon it's refused.
  - Co-op: the start is refused and names the member who hasn't picked; kill XP reaches both players; one death keeps
    that member's trees.
