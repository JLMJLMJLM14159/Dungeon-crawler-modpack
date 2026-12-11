# Workbench Steps Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A client-only Forge 1.20.1 mod that replaces Truly Modular's Modular Workbench screen with a full-window, step-by-step screen (Item → Part → New part → Materials → Done), drawn entirely by us, while Truly Modular's menu, slots, packets and server checks do all item handling.

**Architecture:** `ScreenEvent.Opening` swaps Truly Modular's `CraftingScreen` for our `StepsScreen` on the same `CraftingScreenHandler`. Pure logic (step state, search filter, stat diffs, edit-packet bytes) lives in small classes with JUnit tests; Minecraft-facing panels call Truly Modular's public API (`ItemModule`, `SlotProperty`, `AllowedSlots`, `CraftingConditionProperty`, `CraftAction`, `AllowedMaterial`, `SkinOptions`, `CreateItemOption`, `StatListWidget`) and send its existing edit packet (`handler.editPacketID`).

**Tech Stack:** Java 17, Forge 1.20.1-47.4.29, ModDevGradle legacyforge 2.0.149, Modular Item API 1.1.49 + Truly Modular Arsenal 1.13 (Modrinth maven), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-11-workbench-steps-design.md`

## Global Constraints

- mod_id `workbenchsteps`, name "Workbench Steps", group `com.workbenchsteps`, version 1.0.0, client-only (`displayTest="IGNORE_SERVER_VERSION"`), depends on `miapi` `[1.1.49,)`.
- Project at `/home/user/workbench-steps-1.20.1`, copied to `workbench-steps/` in the modpack repo; release notes `release-notes/workbench-steps-1.0.0.md`; jar `workbenchsteps-1.20.1-1.0.0.jar` (the updater script picks it up by that name).
- Theme: background #141317, panel #23212a, panel border #3a3642, row #2c2933, selected row #3d3320 with #e0a040 border, accent #e0a040, text #e8e4dc, muted #a8a1ae, good #8fd18f, bad #f08a7a. Vanilla font (no new font).
- Never send anything to the server except through `CraftingScreenHandler.addSlotByClient`, `removeSlotByClient` and `Networking.sendC2S(handler.editPacketID, …)` with Truly Modular's own payload layout.
- A client config `useStepsScreen = true` (forge client config); false = Truly Modular's screen opens as before.
- Unknown edit options (anything registered besides `replace`, `cosmetic`, `skin`, `create`) are listed in step 2 and shown with their own `EditOption.getGui(...)` inside our step area.

## Review Focus

1. Leaving step 4 (Back, picking another part, closing the screen) with materials in the slot → items return to the player (via `removeSlotByClient`), never vanish. Tested in Task 6 in-game checklist.
2. Inventory full when a material slot closes → the item stays in the workbench inventory and comes back on close (Truly Modular's `removed()`); nothing deleted. In-game check in Task 6.
3. Item taken out of the item slot while in step 2–4 → screen goes back to step 1 and closes any material slots. Unit test in Task 2 (`itemRemovedResetsToItemStep`), wiring in Task 6.
4. Window resized / GUI scale changed mid-step → `init()` rebuilds widgets without losing the current step, selected part or option, and without re-adding material slots twice. Task 6 in-game check.
5. Search text that matches nothing → empty list shows "No parts match", Next disabled. Unit test in Task 3.

---

### Task 1: Project scaffold that opens an empty themed screen

**Files:**
- Create: `/home/user/workbench-steps-1.20.1/{build.gradle,settings.gradle,gradle.properties,gradlew,gradle/}` (copy from mana-charms; deps below)
- Create: `src/main/java/com/workbenchsteps/WorkbenchSteps.java`, `Config.java`, `client/StepsScreen.java`, `client/Theme.java`
- Create: `src/main/templates/META-INF/mods.toml`, `src/main/resources/assets/workbenchsteps/lang/en_us.json`

**Interfaces:**
- Produces: `StepsScreen extends AbstractContainerScreen<CraftingScreenHandler>` with ctor `(CraftingScreenHandler, Inventory, Component)`; `Theme` int constants named as in Global Constraints (`BG, PANEL, BORDER, ROW, ROW_SELECTED, ACCENT, TEXT, MUTED, GOOD, BAD`) and `static void panel(GuiGraphics g, int x, int y, int w, int h)`, `static void button(GuiGraphics g, int x, int y, int w, int h, Component label, boolean enabled, boolean hovered)`.
- Dependencies: `modImplementation 'maven.modrinth:modular-item-api:1.1.49-1.20.1-neoforge'`, `modRuntimeOnly 'maven.modrinth:truly-modular-arsenal:1.13-1.20.1-neoforge'`, plus the runtime deps already used in the test env (architectury 9.2.14+forge, caelus 3.2.0+1.20.1); `testImplementation 'org.junit.jupiter:junit-jupiter:5.10.2'`.

- [ ] Step 1: Scaffold; `WorkbenchSteps` registers `Config` (client) and, on `ScreenEvent.Opening` when `event.getNewScreen() instanceof CraftingScreen cs && Config.useStepsScreen`, `event.setNewScreen(new StepsScreen(cs.getMenu(), player.getInventory(), cs.getTitle()))`.
- [ ] Step 2: `StepsScreen` fills the window: `imageWidth = width - 16`, `imageHeight = height - 16`, draws header "Modular Workbench" + step bar placeholder; player inventory slots and slot 36 (item slot) repositioned via reflection-free `Slot.x/y` assignment (they are public, non-final in 1.20.1 mappings: use an access transformer for `net.minecraft.world.inventory.Slot` `x`/`y` if final).
- [ ] Step 3: `./gradlew build` → BUILD SUCCESSFUL; `runClient`, right-click a workbench → our themed screen opens, item slot accepts a sword, closing returns nothing lost. Screenshot.
- [ ] Step 4: Commit "Workbench Steps: scaffold and empty screen".

### Task 2: Step flow state (pure)

**Files:** Create `src/main/java/com/workbenchsteps/flow/StepFlow.java`, `flow/Step.java`; Test `src/test/java/com/workbenchsteps/flow/StepFlowTest.java`

**Interfaces:**
- Produces: `enum Step { ITEM, PART, OPTION, MATERIALS, DONE }`; `final class StepFlow<P, O>` with `Step step()`, `P part()`, `O option()`, `boolean hasItem()`, `void setItemPresent(boolean present)`, `void choosePart(P part)` (→ PART stays, enables Next), `void next()`, `void back()`, `void chooseOption(O option)`, `void crafted()` (→ DONE), `void changeAnotherPart()` (→ PART, clears part/option), `boolean canNext()`, `boolean canBack()`.

- [ ] Step 1: Tests: `startsAtItem`; `itemPresentGoesToPart` (setItemPresent(true) from ITEM → PART); `nextNeedsPart` (canNext false at PART until choosePart); `backFromOptionKeepsPart`; `itemRemovedResetsToItemStep` (from MATERIALS, setItemPresent(false) → ITEM, part and option null); `craftedThenChangeAnother` (crafted → DONE; changeAnotherPart → PART with nulls); `cannotBackFromItem`.
- [ ] Step 2: `./gradlew test` → fails (classes missing). Step 3: implement. Step 4: `./gradlew test` → PASS. Step 5: commit.

### Task 3: Search filter and stat diff (pure)

**Files:** Create `flow/OptionFilter.java`, `flow/StatDiff.java`; Tests `flow/OptionFilterTest.java`, `flow/StatDiffTest.java`

**Interfaces:**
- Produces: `static <T> List<T> OptionFilter.filter(List<T> all, Function<T,String> name, String query)` — case-insensitive, every space-separated word must appear in the name, blank query returns `all`; `record StatDiff(String name, double before, double after, boolean lowerIsBetter)` with `boolean changed()` (|after−before| > 1e-4), `int direction()` (+1 better, −1 worse, 0 same, honouring `lowerIsBetter`), `String format(double v)` (up to 2 decimals, no trailing zeros: 4.8, 9.6, 265).

- [ ] Step 1: Tests: `blankReturnsAll`; `matchesWordsInAnyOrder` ("blade kat" matches "Katana Blade"); `noMatchEmpty` ("zzz" → empty); `diffDirection` (6→4.8 = −1, 0→5 = +1, lowerIsBetter 1.6→1.2 = +1); `formatTrims` (4.80→"4.8", 265.0→"265", 7.6833→"7.68").
- [ ] Step 2–4: fail, implement, pass. Step 5: commit.

### Task 4: Edit packets (pure bytes)

**Files:** Create `net/EditPackets.java`; Test `net/EditPacketsTest.java`

**Interfaces:**
- Produces: `static FriendlyByteBuf EditPackets.edit(String optionKey, int[] position, FriendlyByteBuf payload)` = writeUtf(optionKey), writeVarIntArray(position), then payload bytes (matches Truly Modular's `EditView` craft); `static FriendlyByteBuf EditPackets.skin(String skinKey)` = writeUtf(skinKey); `static FriendlyByteBuf EditPackets.create(String itemId, String moduleName, int count, FriendlyByteBuf craftAction)` = writeUtf, writeUtf, writeInt, then bytes; `static int[] EditPackets.position(@Nullable ModuleInstance instance, @Nullable ModuleSlot slot)` (instance.calculatePosition, else slot.parent position + slot.id, else empty).
- [ ] Step 1: Tests (no Minecraft bootstrap needed; `FriendlyByteBuf(Unpooled.buffer())`): `editLayoutRoundTrips` (read back key, array [0,2], payload bytes equal); `skinIsJustUtf`; `createLayout`.
- [ ] Step 2–4. Step 5: commit.

### Task 5: Steps 1–3 on screen (item, parts tree, option list, preview, stats)

**Files:** Create `client/PartTree.java`, `client/OptionList.java`, `client/PreviewPanel.java`, `client/StatsPanel.java`, `client/Workbench.java`; Modify `client/StepsScreen.java`

**Interfaces:**
- Consumes: Tasks 2–4.
- Produces: `Workbench` (client helper over the open menu): `ItemStack item()`, `List<PartNode> parts()` where `record PartNode(String label, int depth, ModuleSlot slot, @Nullable ModuleInstance instance, boolean cosmetic)` built from `ItemModule.getModules(item)` and `SlotProperty.getSlots(...)` recursively (cosmetic = slotType "cosmetic"); `List<EditChoice> editChoices(PartNode)` where `record EditChoice(String key, EditOption option, Component label)` from `RegistryInventory.editOptions.getFlatMap()` filtered by `isVisible(context)`; `List<ReplaceChoice> replaceChoices(PartNode)` where `record ReplaceChoice(ItemModule module, Map<String,String> data, Component name, boolean allowed, List<Component> reasons)` built exactly like `ReplaceView` (empty module if instance null or `CanChildBeEmpty`, `AllowedSlots.allowedIn`, `CraftingConditionProperty.isVisible/isCraftable/getReasonsForCraftable`, `ReplaceView.optionSuppliers`, sorted by `PriorityProperty`); `ItemStack previewReplace(PartNode, ReplaceChoice)` via `CraftAction(item, slot, module, player, bench, data)` + `linkInventory(menu.inventory, 1)` + `getPreview()`; `List<StatDiff> stats(ItemStack before, ItemStack after)` via `StatListWidget.setAttributeCaches` + `collectWidgets`, keeping `SingleStatDisplayDouble` entries (name from its `text`, `inverse` = lowerIsBetter).
- [ ] Step 1: Implement panels: step bar (5 cells, done = green ✓, current = amber), left column preview (item rendered with `GuiGraphics.renderItem` under a scaled, mouse-drag-rotated pose; shows the option being hovered/selected) and "Now → After" `StatsPanel` (only changed stats coloured, unchanged in muted), right area per step: ITEM (item slot + inventory + "Create new item" list from `CreateItemOption.createAbleItems` when slot empty), PART (indented tree, "+ add <slot>" for empty slots, then the part's edit choices as buttons: Replace, Cosmetic, Skins, unknown ones), OPTION (EditBox search + scroll list rows: name, cost "2 iron" from `AllowedMaterial`'s json cost × material name hint, red row + reasons tooltip when `!allowed`; "No parts match" when empty), Back/Next buttons.
- [ ] Step 2: `./gradlew build`; runClient: iron sword → step 2 lists Handle/Pommel/Guard/Blade; Blade → Replace → katana row hover changes preview and stats show Damage 6 → 4.8 red; search "kat" leaves Katana only; "zzz" shows "No parts match". Screenshot each.
- [ ] Step 3: Commit.

### Task 6: Step 4 materials + craft, step 5 done

**Files:** Create `client/MaterialsPanel.java`; Modify `client/Workbench.java`, `client/StepsScreen.java`

**Interfaces:**
- Produces: `Workbench.openMaterialSlots(PartNode, ReplaceChoice) -> List<MutableSlot>`: builds `CraftAction`, `forEachCraftingProperty` over the preview; for each property with `getSlotPositions()` add `new MutableSlot(menu.inventory, start + i, x, y)` through `menu.addSlotByClient` (positions are ours, inside the materials panel); properties with a non-null `createGui` other than `AllowedMaterial` are embedded as their own widget. `Workbench.closeMaterialSlots()` → `menu.removeSlotByClient` for each. `Workbench.craftCheck()` → `action.fullCanPerform()`, result-equal and negative-durability warnings, same as `CraftViewRework.update`. `Workbench.craft(String optionKey, PartNode, ReplaceChoice)` → `setBuffers` equivalent (`writeData(data, null, ctx)` per property), `canPerform()`, then `Networking.sendC2S(menu.editPacketID, EditPackets.edit(optionKey, position, action.toPacket(...)))`; for create: `EditPackets.create(...)` wrapped the same way with key `create`.
- [ ] Step 1: Implement MaterialsPanel: one big slot per material with "have / need" (`AllowedMaterial.property.materialCostClient/materialRequirementClient`, green when enough), "Accepts: iron, gold, …" (`getAllowedKeys`), warnings list, player inventory under it, Craft button (disabled with reasons on hover). After craft → DONE: result + "Change another part" / "Finish" (closes screen). Screen `removed()` and every step change away from MATERIALS call `closeMaterialSlots()`.
- [ ] Step 2: In-game checklist (screenshots): katana with 64 iron → 62 iron left in slot, blade is katana, preview matched; Back from step 4 with iron in slot → iron back in inventory; close screen with iron in slot → iron back; full inventory + close → nothing lost; Greatsword with 5 iron → Craft disabled, reason shown; remove pommel (Empty) and re-add; create a Sword from an empty slot; Weapon Leveling level 10 survives a blade change; resize window mid step 4 → still step 4, one slot.
- [ ] Step 3: Commit.

### Task 7: Skins and Cosmetic panels

**Files:** Create `client/SkinsPanel.java`; Modify `client/StepsScreen.java`, `client/Workbench.java`

**Interfaces:**
- Produces: `Workbench.skins(PartNode) -> List<SkinChoice>` with `record SkinChoice(String key, Component name, boolean allowed, List<Component> reasons)` from `SkinOptions.skins.get(instance.module)` (+ "Default" = ""), allowed via the skin's condition like `SkinButton`; `Workbench.previewSkin(PartNode, String key)` (copy item, set `moduleData "skin"`, `writeToItem`, `ModularItemCache.clearUUIDFor`); `Workbench.applySkin(PartNode, String key)` → `EditPackets.edit("skin", position, EditPackets.skin(key))`. Cosmetic = the OPTION/MATERIALS flow with option key `cosmetic` on cosmetic slots.
- [ ] Step 1: SkinsPanel: search box + grid of skin names (current one marked), hover previews, click applies (no materials). Cosmetic slots appear in the part tree under their parent with a "cosmetic" tag.
- [ ] Step 2: In game: apply a skin, preview matched, survives reopening; add a cosmetic part if Arsenal offers one on the sword (else note none available). Screenshots. Commit.

### Task 8: Release

**Files:** Create `README.md`, `/home/user/dungeon-crawler-modpack/workbench-steps/` (copy, no build dirs), `release-notes/workbench-steps-1.0.0.md`; Modify repo `README.md` (mods table row)

- [ ] Step 1: `./gradlew build test` → PASS. Step 2: copy to repo, commit, push; confirm the Release run succeeds and `workbenchsteps-1.20.1-1.0.0.jar` is attached. Step 3: add a card to the download page artifact (upload zip, edit_version). Step 4: send the user the screenshots.
