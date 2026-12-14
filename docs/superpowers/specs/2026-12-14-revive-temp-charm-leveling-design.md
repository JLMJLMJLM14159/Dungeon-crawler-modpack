# Revive, Temp on death, Charm Leveling

Approved in chat on 2026-12-14.

## Why
Dead teammates sit out too long (until the party goes down a floor). Ring/charm progression should reuse Lukas'
Weapon Leveling so it looks and feels like weapon levels.

## 1. Temp stays Temp on death (Deep Pockets)
- Dying in a run no longer halves Temporary; the inventory EG gives back keeps its Temporary items.
- Team beats the floor while you are dead/spectating: Temporary becomes Safe in full (FloorCleared, as now).
- Leaving without beating the floor halves it as today: /give-up, kicked, the whole team dying (RUN_OVER), dying
  solo/last (checked on respawn: no longer in a run), or the run ending while offline (login).
- Temp curios don't exist (Temp items can't be moved); nothing changes there.

## 2. Downed + revive (Endless Generation)
- Only in party runs while another member is still up. Solo/last player: death as now.
- Lethal damage instead leaves you downed at 1 HP: crawling pose, slow, can't attack/use items/interact; mobs
  ignore you and you take no damage (except void / /kill). Action bar countdown; teammates get a chat message.
- A run-mate right-clicks you: up at once with 6 HP (3 hearts).
- Bleed-out after `downedSeconds` (config, default 30): you die for real, then spectate until the next floor as now.
- If every member still up is downed, they all die (run ends as normal).
- Config `downedSeconds` (0 = off), `reviveHealth`.

## 3. Charm Leveling (new mod `charmleveling`) + Mana Charms power API
- Mana Charms 1.4.0 adds `com.manacharms.api.CharmPowerEvent` (stack, wearer or null, multiplier) and
  `CharmUsedEvent` (player, stack). Each item's main number is multiplied by its power; mana costs and the
  downsides of Glass/Berserker are not. Tooltip shows "Power +N%" when not 100%.
- Charm Leveling (depends on Mana Charms, Weapon Leveling, Curios):
  - Weapon Leveling datapack entries make every ring/charm levelable (its tooltip, toast, curve); max level 50.
  - XP: kills while worn (Weapon Leveling's mob XP list amounts, default 1) to every equipped ring/charm; a use of
    an active ring gives 1 XP.
  - Power = 1 + level x perLevel; perLevel config per item (default 0.02; dash and leap 0.01).

## Approaches considered
- Revive: an existing revive mod (hold to revive, own death handling) vs. built into EG. EG chosen: it owns
  run/party/spectate rules and the user wants a plain right-click.
- Leveling: own XP system vs. Weapon Leveling compat. The user chose a separate compat mod using Weapon Leveling.
