# Workbench Steps: a step-by-step screen for the Truly Modular workbench

## Why

The Modular Workbench screen in Truly Modular (Modular Item API 1.1.49, Forge 1.20.1) is cramped and the user finds
it buggy: a fixed 338×199 box, a parts list about 5 rows tall, a small preview, and a mostly empty stats box. Truly
Modular's development has moved to 1.21.1, so its 1.20.1 screen won't be fixed upstream. The pack stays on 1.20.1.

The user picked **approach 2b** and **layout C, "one step at a time"**, from three mockups
(https://claude.ai/artifact/BZpeyD2w3ZfbS95JyxEQhm#artboard-LayoutC), in the pack's dark dungeon theme.

## Goals

- Replace the workbench screen with a new one that fills the window and walks the player through changing a weapon:
  **1 Item → 2 Part → 3 New part → 4 Materials → 5 Craft**, with Back/Next.
- Always visible on the left: a big turnable preview of the item (showing the result being previewed) and a
  "now → after" stat list with green ▲ / red ▼ for stats that change.
- Step 2 shows every part of the item as a tree (handle → pommel, guard, blade…), with empty slots as "+ add".
- Step 3 lists the options for that part, with a search box, each option's material cost and whether the player has
  enough (green/red), and the reason when one can't be made (e.g. "needs 6 iron, you have 5").
- Dark dungeon theme (#141317 background, #23212a panels, amber #e0a040 accent), Minecraft-style pixel text.
- Everything Truly Modular's own screen can do must still be possible (creating a new item, replacing parts, removing
  parts, Modify/tweak options, skins, cosmetics and any edit options other add-ons register).

## Non-goals

- No changes to what can be crafted, costs or stats: crafting rules stay Truly Modular's.
- No server-side changes; Truly Modular's existing packets do the crafting.
- Not ported to 1.21.1 / Truly Modular 2.x.

## Anti-goals (failure even if it works)

- Anything that can lose or duplicate items (material slots, the item slot, closing the screen mid-craft).
- Crafting something different from what the preview showed.
- Hiding an option Truly Modular offers so it can no longer be reached.

## Approaches considered

1. **Move and resize Truly Modular's own widgets** (mixin into its screen). Least work, but keeps its fixed-size
   widgets and the bugs the user dislikes. Rejected by the user.
2. **Brand-new screen that drives Truly Modular's crafting itself** — chosen by the user. Our own screen for Truly
   Modular's existing workbench menu; our own parts tree, option list, preview and stat comparison, built on Truly
   Modular's public classes (`ItemModule`, `SlotProperty`, `AllowedSlots`, `CraftingConditionProperty`,
   `CraftAction`, the menu's `EditContext`). Two variants were weighed:
   - 2a: embed Truly Modular's own panels for materials, Modify and Skins.
   - **2b (chosen): everything on screen is ours**, including the materials step, the craft button, the Cosmetic
     ("Modify") panel, the Skins panel, Overview and Create. Only the menu stays Truly Modular's: its slots, its
     add-slot/remove-slot/craft/edit packets and its server checks, so item handling stays its tested code.
     Edit options we don't know (the dev-mode property editor, options other add-ons register) still appear, shown
     with their own Truly Modular panel inside our step area, so nothing becomes unreachable.
4. **Own screen and own server-side menu.** About twice the work, must be on the server, and Cosmetic/Skins/other
   add-ons' options would need rebuilding or dropping; it would look the same as 2b. Rejected: more risk of item
   loss/duplication bugs for no visible gain.
3. **New look only** (texture/colour pack). Doesn't change the layout. Rejected.

## How it works (decided)

- **A separate client-side mod**, "Workbench Steps" (`workbenchsteps`), Forge 1.20.1, needs Modular Item API 1.1.49.
  Not needed on servers. It lives in this repo like the other custom mods and is released the same way.
- It replaces only the screen; the menu (`CraftingScreenHandler`), its slots and its packets are Truly Modular's.
- **Step 1 – Item:** the item slot plus "Create new item" (Truly Modular's create option, shown in the step area) when
  the slot is empty. Putting a modular item in moves to step 2.
- **Step 2 – Part:** the parts tree. Choosing a part offers what Truly Modular allows for it: **Replace** (goes to
  step 3), **Cosmetic slots** and **Skins**, each drawn by us (Skins: a searchable grid of the part's skins with a
  preview on hover; Cosmetic: the cosmetic slots with what's in them). Unknown edit options fall back to their own
  Truly Modular panel.
- **Step 3 – New part:** searchable list from the same sources Truly Modular's list uses (allowed modules, "Empty
  Slot" where allowed, options other add-ons supply). Hovering previews; clicking selects and enables Next.
- **Step 4 – Materials:** our panel for the chosen option: one material slot per material the part needs (added
  through the menu's add-slot packet, as Truly Modular does), the cost and how much is in the slot (green/red), which
  materials are allowed, the player inventory below, and our Craft button, which sends Truly Modular's craft packet.
  The server re-checks everything before taking anything.
- **Step 5 – Done:** shows the result and "Change another part" (back to step 2) / "Finish".
- **Inventory (my call):** the full player inventory shows in steps 1 and 4, where items go into slots; steps 2
  and 3 hide it to make room, so shift-click into the workbench works in steps 1 and 4.
- Back always works and never consumes anything; closing the screen returns items the way Truly Modular does now.

## Left to the builder

- Exact sizes and spacing (scale with the window; minimum is the vanilla 854×480 window at GUI scale 2).
- How the preview is drawn (reuse Truly Modular's item preview renderer where possible).
- Text/translation keys (English only for now).
- Whether step 5 is its own screen state or a message in step 4.

## Testing

In the test client with Truly Modular 1.13 / API 1.1.49: convert an iron sword, replace its blade with a katana
blade, remove and re-add a pommel, use a Modify option and a skin, create a new item from scratch, try an option with
too few materials, and close the screen mid-way with materials in the slots. Check nothing is lost or duplicated and
the result matches the preview. Check Weapon Leveling's level survives a part change.
