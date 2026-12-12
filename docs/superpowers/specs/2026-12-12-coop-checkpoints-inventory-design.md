# Co-op, checkpoints, safe/temporary inventory, broken weapon icons

## Why
Dying should cost something (it doesn't now: keepInventoryOnDeath keeps everything). Friends should be able to play a
run together over e4mc. Deep runs need a way to not restart from floor 1. Broken Truly Modular weapons show a blank icon.

## Decided with the user
1. **Broken weapon icons.** Lukas' Weapon Leveling swaps a broken weapon for `weaponleveling:broken_item` holding the
   weapon in NBT (`Item`). It has no model; Truly Modular weapons draw blank. A small client mod draws the stored weapon
   with a crack over it. (Only existing fix is the Tetra compat; nothing for Truly Modular.)
2. **Refill**: entering the dungeon, going down a floor, and going home refill health, hunger and mana (Mana Bar, if
   installed).
3. **Waystone** (checkpoint item): recipe 1 nether star + 4 diamond blocks + 4 crying obsidian. Crying obsidian is a
   relatively rare chest drop in the example dungeon. Right-click on a floor deeper than your checkpoint: the item is
   used up and that floor becomes your checkpoint; runs start there, at that floor's difficulty. In a party the leader's
   checkpoint counts.
4. **Co-op parties**: `/party invite <name>`, `accept`, `leave`, `list`, `kick <name>`, `disband`. The creator leads;
   only the leader kicks, disbands and starts the run, which brings everyone in. One shared dungeon (rooms, boss, way
   down). A member who dies loses that floor's temporary items, keeps safe items, and spectates until the party goes
   down, then comes back on the new floor with the rest (refilled). The run ends when every member is dead or has given
   up. e4mc is added to the modpack as is (Open to LAN).
5. **Safe/temporary inventory** (new mod): a scrollable, searchable storage panel next to the normal inventory with
   unlimited counts, split into Safe and Temporary. In the dungeon, pickups go to Temporary. Items taken out of
   Temporary carry a "Temporary" mark. Dying or giving up deletes Temporary and marked items. Beating a floor's boss
   moves Temporary into Safe and clears marks. Outside the dungeon everything is safe (things made at the base are
   always safe). The normal 36 slots keep vanilla stack sizes, so other mods keep working.

   **Changed with the user (after 1.9.0):**
   - **No separate inventory**: the 27 main inventory slots go away. Only the hotbar (9), the 4 armor slots and the
     offhand stay as normal slots; everything else lives in Safe or Temporary.
   - **Stacks of up to 512** per storage slot (not unlimited), so the count fits on the slot. More than 512 of an item
     fills several slots, and slots of the same item are grouped next to each other.
   - **What stacks to 512**: every item that is exactly the same (same item and same data), including items that
     normally stack to 16 (ender pearls, eggs, snowballs, signs, honey bottles...) and items that normally don't stack
     (potions, enchanted books, totems, buckets, music discs...).
   - **What never stacks**: anything with durability (tools, weapons, armor, Truly Modular items, broken weapons),
     because each one wears differently. Each takes its own slot.
   - Out of storage onto the hotbar, a stack follows the game's normal limit (64, 16 or 1); the rest stays in storage.
   - **Temporary is locked (Deep Pockets 1.1.0)**: temporary items can be seen but not taken out, held, worn, crafted
     with or shot until the floor's boss is dead. Clicking loot in a dungeon chest puts it straight into Temporary.

## Approaches (picked first in each)
- Icons: render the contained item in the GUI (picked) vs. a fixed "broken" texture (loses which weapon it was).
- Inventory: separate storage panel (picked) vs. raising stack sizes in vanilla slots (breaks Curios, the workbench,
  Quick Loot and anything reading slots).
- Co-op: one shared run per party (picked) vs. separate runs in one world (today).

## Builder's calls
- Spectating while dead (rather than waiting at base).
- Mana refill through a soft dependency on Mana Bar.
- Names: mod "Broken Weapon Icons", item "Waystone", inventory mod "Deep Pockets".
