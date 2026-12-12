# Workbench Steps (Forge 1.20.1)

A new screen for [Truly Modular](https://modrinth.com/mod/modular-item-api)'s Modular Workbench.
Instead of one crowded panel you go through four steps:

1. **Item**: put a modular item in the slot at the top left, or make a new one (sword, tool, polearm, ...).
2. **Part**: pick a part of the item from a tree (handle, guard, blade, ...), then what to do with it:
   *Replace part*, *Change look* (cosmetic slots) or *Skins*.
3. **Change**: pick what the part becomes from a searchable list. Hover over any option to see the
   item change in the preview and its stats compared (*Now → After*, green better, red worse).
   Options you can't make yet are greyed out; hover to see why.
4. **Craft**: put materials in the material slot. It shows how much you have against what's needed,
   and the result updates with the material you put in. Press **Craft**.

Skins are picked the same way in step 3 and applied straight away (they cost nothing).

## Your materials are never eaten

- Only what the craft needs is used. Put in a stack of 64 diamonds for a part that needs 2 and
  you get 62 back.
- Going **Back** from step 4, or closing the screen, puts everything in the material slot back into
  your inventory. If your inventory is full, it waits in the workbench and comes back when you close
  the screen (dropped at your feet if there is still no room), exactly as Truly Modular does.
- The craft is sent to the server with Truly Modular's own packet, and the server checks everything
  again before it takes anything. If it doesn't go through, the screen says so and nothing is used.

## With Deep Pockets

[Deep Pockets](../deep-pockets) storage is shown in all the free space above the hotbar on steps 1 and 4,
so you can search it and shift-click materials straight into the material slot.

## How it works

Only the screen is new. The workbench's menu, slots, crafting rules, previews and packets are all
Truly Modular's, so everything it allows (and nothing it doesn't) can be crafted. Edit options added
by other mods that this screen doesn't know open Truly Modular's own screen instead.

**Client-only.** Install it on clients; servers don't need it, and players without it just see
Truly Modular's normal screen.

Needs Modular Item API 1.1.49 or newer for 1.20.1 (and something that adds parts, like Truly Modular: Arsenal).

## Config

`config/workbenchsteps-client.toml`

| Option | Default | |
|---|---|---|
| `useStepsScreen` | `true` | Set to `false` to get Truly Modular's own screen back. |
