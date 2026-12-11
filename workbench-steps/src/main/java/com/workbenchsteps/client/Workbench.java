package com.workbenchsteps.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.workbenchsteps.flow.StatDiff;
import com.workbenchsteps.net.EditPackets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import smartin.miapi.blocks.ModularWorkBenchEntity;
import smartin.miapi.client.gui.InteractAbleWidget;
import smartin.miapi.client.gui.MutableSlot;
import smartin.miapi.client.gui.crafting.CraftingScreenHandler;
import smartin.miapi.client.gui.crafting.crafter.replace.CraftOption;
import smartin.miapi.client.gui.crafting.crafter.replace.ReplaceView;
import smartin.miapi.client.gui.crafting.statdisplay.SingleStatDisplayDouble;
import smartin.miapi.client.gui.crafting.statdisplay.StatListWidget;
import smartin.miapi.craft.CraftAction;
import smartin.miapi.item.ModularItemStackConverter;
import smartin.miapi.item.modular.StatResolver;
import smartin.miapi.modules.ItemModule;
import smartin.miapi.modules.ItemModule.ModuleInstance;
import smartin.miapi.modules.edit_options.CreateItemOption.CreateItemOption;
import smartin.miapi.modules.conditions.ConditionManager;
import smartin.miapi.modules.edit_options.EditOption;
import smartin.miapi.modules.edit_options.skins.Skin;
import smartin.miapi.modules.edit_options.skins.SkinOptions;
import smartin.miapi.modules.material.AllowedMaterial;
import smartin.miapi.modules.properties.AllowedSlots;
import smartin.miapi.modules.properties.CanChildBeEmpty;
import smartin.miapi.modules.properties.CraftingConditionProperty;
import smartin.miapi.modules.properties.PriorityProperty;
import smartin.miapi.modules.properties.SlotProperty;
import smartin.miapi.modules.properties.SlotProperty.ModuleSlot;
import smartin.miapi.modules.properties.util.CraftingProperty;
import smartin.miapi.network.Networking;
import smartin.miapi.registries.RegistryInventory;

/**
 * Everything the screen needs from Truly Modular, in one place: the item's parts, what each part can become, previews,
 * stats, material slots, and sending the craft. Item handling always goes through Truly Modular's menu and packets.
 */
public final class Workbench {
    public static final String SLOT_DEFAULT = "default";
    public static final String SLOT_COSMETIC = "cosmetic";

    /** One row of the parts tree. {@code instance} is null for an empty slot. */
    public record PartNode(Component label, @Nullable Component material, int depth, ModuleSlot slot,
                           @Nullable ModuleInstance instance, boolean cosmetic) {
        int[] position() {
            return EditPackets.position(instance, slot);
        }
    }

    /** Something that can be done to a part: Replace, Cosmetic, Skins, or another mod's option. */
    public record EditChoice(String key, EditOption option, Component label) {
    }

    /** One thing a part can become. */
    public record ReplaceChoice(ItemModule module, Map<String, String> data, Component name, boolean allowed,
                                List<Component> reasons, @Nullable String cost) {
        boolean isEmpty() {
            return module == ItemModule.empty;
        }
    }

    /** A new item that can be made from nothing. */
    public record CreateChoice(CreateItemOption.CreateItem item, Component name) {
    }

    /** What is being crafted in step 4: which option, on which part, becoming what. */
    public static final class Job {
        final String key;
        final EditOption option;
        final Ctx ctx;
        final ItemModule module;
        final Map<String, String> data;
        @Nullable final CreateItemOption.CreateItem create;
        final CraftAction action;

        Job(String key, EditOption option, Ctx ctx, ItemModule module, Map<String, String> data,
            @Nullable CreateItemOption.CreateItem create, Container inventory) {
            this.key = key;
            this.option = option;
            this.ctx = ctx;
            this.module = module;
            this.data = data;
            this.create = create;
            this.action = new CraftAction(ctx.getItemstack(), ctx.getSlot(), module, ctx.getPlayer(), ctx.getWorkbench(),
                    data);
            this.action.setItem(create != null ? ctx.getItemstack() : inventory.getItem(0));
            this.action.linkInventory(inventory, 1);
        }

        /** The option's own payload: the craft action, wrapped for "create". */
        FriendlyByteBuf payload() {
            FriendlyByteBuf craft = action.toPacket(EditPackets.buffer());
            if (create == null) {
                return craft;
            }
            String itemId = BuiltInRegistries.ITEM.getKey(create.getItem().getItem()).toString();
            return EditPackets.create(itemId, create.getBaseModule().getName(), create.getItem().getCount(), craft);
        }
    }

    private final CraftingScreenHandler menu;
    private final List<MutableSlot> materialSlots = new ArrayList<>();

    public Workbench(CraftingScreenHandler menu) {
        this.menu = menu;
    }

    public CraftingScreenHandler menu() {
        return menu;
    }

    /** The item in the workbench, as Truly Modular sees it (vanilla tools are converted to modular ones). */
    public ItemStack item() {
        ItemStack raw = menu.inventory.getItem(0);
        return raw.isEmpty() ? ItemStack.EMPTY : ModularItemStackConverter.getModularVersion(raw).copy();
    }

    public boolean hasModularItem() {
        ItemStack item = item();
        return !item.isEmpty() && !ItemModule.getModules(item).module.equals(ItemModule.empty);
    }

    // ---- Step 2: parts ----

    /** The item's parts as a tree: the base part, then each slot under it, in Truly Modular's order. */
    public List<PartNode> parts() {
        List<PartNode> out = new ArrayList<>();
        ItemStack item = item();
        if (item.isEmpty()) {
            return out;
        }
        ModuleInstance root = ItemModule.getModules(item);
        if (root.module.equals(ItemModule.empty)) {
            return out;
        }
        ModuleSlot base = new ModuleSlot(new ArrayList<>(List.of("melee")));
        base.inSlot = root;
        base.allowed = AllowedSlots.getAllowedSlots(root.module);
        addParts(base, 0, out, false);
        return out;
    }

    private void addParts(ModuleSlot slot, int depth, List<PartNode> out, boolean cosmetic) {
        ModuleInstance in = slot.inSlot;
        Component label;
        Component material = null;
        if (in == null) {
            label = slot.translationKey != null ? Component.translatable(slot.translationKey) : Component.literal("Empty");
        } else {
            label = moduleName(in);
            Component mat = StatResolver.translateAndResolve("[translation.[material.translation]]", in);
            if (mat != null && !mat.getString().isBlank() && !mat.getString().contains("[")) {
                material = mat;
            }
        }
        out.add(new PartNode(label, material, depth, slot, in, cosmetic));
        if (in != null) {
            SlotProperty.getSlots(in).forEach((id, child) -> {
                boolean childCosmetic = SLOT_COSMETIC.equals(child.slotType);
                if (SLOT_DEFAULT.equals(child.slotType) || childCosmetic) {
                    addParts(child, depth + 1, out, childCosmetic);
                }
            });
        }
    }

    public static Component moduleName(ModuleInstance instance) {
        return StatResolver.translateAndResolve("miapi.module." + instance.module.getName(), instance);
    }

    /** What can be done to this part, from Truly Modular's registered edit options (Replace first). */
    public List<EditChoice> editChoices(PartNode part) {
        List<EditChoice> out = new ArrayList<>();
        RegistryInventory.editOptions.getFlatMap().forEach((key, option) -> {
            if ("create".equals(key)) {
                return;
            }
            Ctx ctx = new Ctx(key, option, part.slot(), part.instance(), item());
            try {
                if (option.isVisible(ctx)) {
                    out.add(new EditChoice(key, option, editLabel(key)));
                }
            } catch (RuntimeException ignored) {
                // Another mod's option that can't judge this part: leave it out of this part's list.
            }
        });
        out.sort(Comparator.comparingInt(c -> order(c.key())));
        return out;
    }

    private static int order(String key) {
        return switch (key) {
            case "replace" -> 0;
            case "cosmetic" -> 1;
            case "skin" -> 2;
            default -> 3;
        };
    }

    private static Component editLabel(String key) {
        return switch (key) {
            case "replace" -> Component.translatable("workbenchsteps.edit.replace");
            case "cosmetic" -> Component.translatable("workbenchsteps.edit.cosmetic");
            case "skin" -> Component.translatable("workbenchsteps.edit.skin");
            default -> {
                String k = "miapi.edit.option." + key;
                yield I18n.exists(k) ? Component.translatable(k)
                        : Component.literal(Character.toUpperCase(key.charAt(0)) + key.substring(1));
            }
        };
    }

    // ---- Step 3: what a part can become ----

    /** The same list Truly Modular's Replace view shows, with each option's cost and why it can't be made. */
    public List<ReplaceChoice> replaceChoices(PartNode part) {
        Player player = Minecraft.getInstance().player;
        ModuleSlot slot = part.slot();
        List<ReplaceChoice> out = new ArrayList<>();
        if (part.instance() == null || CanChildBeEmpty.property.isTrue(part.instance())) {
            out.add(choice(slot, ItemModule.empty, new HashMap<>(), player));
        }
        List<CraftOption> options = new ArrayList<>();
        AllowedSlots.allowedIn(slot).stream().distinct().forEach(module -> {
            if (CraftingConditionProperty.isVisible(slot, module, player, null)) {
                options.add(new CraftOption(module, new HashMap<>()));
            }
        });
        Ctx ctx = new Ctx("replace", RegistryInventory.editOptions.get("replace"), slot, part.instance(), item());
        ReplaceView.optionSuppliers.forEach(s -> options.addAll(s.getOption(ctx)));
        options.stream()
                .sorted(Comparator.comparingDouble(o -> PriorityProperty.getFor(o.module())))
                .forEach(o -> out.add(choice(slot, o.module(), o.data(), player)));
        return out;
    }

    private ReplaceChoice choice(ModuleSlot slot, ItemModule module, Map<String, String> data, Player player) {
        ModuleInstance instance = new ModuleInstance(module);
        Component name = module == ItemModule.empty
                ? Component.translatable("workbenchsteps.option.empty")
                : StatResolver.translateAndResolve("miapi.module." + module.getName(), instance);
        boolean allowed = module == ItemModule.empty || CraftingConditionProperty.isCraftable(slot, module, player, null);
        List<Component> reasons = allowed ? List.of()
                : CraftingConditionProperty.getReasonsForCraftable(slot, module, player, null);
        return new ReplaceChoice(module, data, name, allowed, reasons, cost(module));
    }

    /** Just the amount ("2"), for the option list, or null if the module takes no material. */
    @Nullable
    static String costAmount(ItemModule module) {
        String cost = cost(module);
        return cost == null ? null : cost.substring(0, cost.indexOf(' '));
    }

    /** "2 × metal": the material cost from the module's allowedMaterial property, or null if it takes none. */
    @Nullable
    static String cost(ItemModule module) {
        JsonElement element = module.getProperties().get(AllowedMaterial.KEY);
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        JsonObject json = element.getAsJsonObject();
        String amount = json.has("cost") ? StatDiff.format(json.get("cost").getAsDouble()) : "?";
        List<String> groups = new ArrayList<>();
        if (json.has("allowedMaterials")) {
            json.getAsJsonArray("allowedMaterials").forEach(g -> groups.add(g.getAsString()));
        }
        return amount + " × " + (groups.isEmpty() ? "material" : String.join("/", groups));
    }

    /** A job replacing this part (option key "replace", or "cosmetic" for cosmetic slots). */
    public Job replaceJob(PartNode part, ReplaceChoice choice) {
        String key = part.cosmetic() ? "cosmetic" : "replace";
        EditOption option = RegistryInventory.editOptions.get(key);
        if (option == null) {
            key = "replace";
            option = RegistryInventory.editOptions.get(key);
        }
        Ctx ctx = new Ctx(key, option, part.slot(), part.instance(), item());
        return new Job(key, option, ctx, choice.module(), new HashMap<>(choice.data()), null, menu.inventory);
    }

    // ---- Step 1: making a new item ----

    public List<CreateChoice> createChoices() {
        Player player = Minecraft.getInstance().player;
        List<CreateChoice> out = new ArrayList<>();
        CreateItemOption.createAbleItems.stream()
                .filter(c -> c.isAllowed(player, menu.blockEntity))
                .sorted(Comparator.comparingDouble(CreateItemOption.CreateItem::getPriority))
                .forEach(c -> out.add(new CreateChoice(c, c.getName())));
        return out;
    }

    public Job createJob(CreateChoice choice) {
        EditOption option = RegistryInventory.editOptions.get("create");
        CreateItemOption.CreateItem create = choice.item();
        ItemStack stack = create.getItem().copy();
        new ModuleInstance(create.getBaseModule()).writeToItem(stack);
        Ctx ctx = new Ctx("create", option, new ModuleSlot(new ArrayList<>()), new ModuleInstance(create.getBaseModule()),
                stack);
        CreateItemOption.selected = create;
        return new Job("create", option, ctx, create.getBaseModule(), new HashMap<>(), create, menu.inventory);
    }

    // ---- Previews and stats ----

    /** What the item would look like after this job, worked out by the option itself, as Truly Modular does. */
    public ItemStack preview(Job job) {
        try {
            setData(job);
            ItemStack out = job.option.preview(job.payload(), job.ctx);
            return out == null ? ItemStack.EMPTY : out;
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    /** The double-valued stats Truly Modular's stat list would show, before and after. */
    public static List<StatDiff> stats(ItemStack before, ItemStack after) {
        List<StatDiff> out = new ArrayList<>();
        if (before.isEmpty() && after.isEmpty()) {
            return out;
        }
        ItemStack b = before.isEmpty() ? after : before;
        ItemStack a = after.isEmpty() ? before : after;
        try {
            StatListWidget.setAttributeCaches(b, a);
            for (InteractAbleWidget w : StatListWidget.collectWidgets(b, a)) {
                if (w instanceof SingleStatDisplayDouble d) {
                    String name = d.text.resolve(a).getString();
                    double vb = d.convert.apply(d.getValue(b));
                    double va = d.convert.apply(d.getValue(a));
                    out.add(new StatDiff(name, vb, va, d.inverse));
                }
            }
        } catch (RuntimeException ignored) {
            // A stat that can't read this item is skipped, as Truly Modular's own list would show nothing.
        }
        return out;
    }

    // ---- Step 4: materials and crafting ----

    private void setData(Job job) {
        Map<String, String> data = new HashMap<>(job.data);
        job.action.forEachCraftingProperty(job.ctx.getItemstack(), (property, instance, stacks, start, end, buf) -> {
            try {
                property.writeData(data, null, job.ctx);
            } catch (RuntimeException ignored) {
                // A property that needs its own panel's input keeps its defaults.
            }
        });
        job.action.setData(data);
    }

    /** Opens one workbench slot per material the job needs, at the given screen positions (one per slot). */
    public List<MutableSlot> openMaterialSlots(Job job, int x, int y) {
        closeMaterialSlots();
        ItemStack preview = job.action.getPreview();
        int[] index = {0};
        job.action.forEachCraftingProperty(preview, (property, instance, stacks, start, end, buf) -> {
            int n = property.getSlotPositions().size();
            for (int i = 0; i < n; i++) {
                MutableSlot slot = new MutableSlot(menu.inventory, start + i, x + index[0] * 26, y);
                index[0]++;
                materialSlots.add(slot);
                menu.addSlotByClient(slot);
            }
        });
        return materialSlots;
    }

    public List<MutableSlot> materialSlots() {
        return materialSlots;
    }

    /** Closes the material slots; whatever is in them goes back to the player (Truly Modular's quick-move). */
    public void closeMaterialSlots() {
        for (Slot slot : materialSlots) {
            menu.removeSlotByClient(slot);
        }
        materialSlots.clear();
    }

    /** Can the job be crafted now, and if not, why (the same checks as Truly Modular's craft button). */
    public Pair<Boolean, List<Component>> check(Job job) {
        List<Component> warnings = new ArrayList<>();
        setData(job);
        Pair<Map<CraftingProperty, Boolean>, Boolean> result = job.action.fullCanPerform();
        boolean ok = result.getSecond();
        ItemStack preview = job.action.getPreview();
        if (job.create == null && ItemStack.matches(preview, job.ctx.getItemstack())) {
            warnings.add(Component.translatable("miapi.ui.craft.result_equal_warning"));
            ok = false;
        }
        if (preview.getDamageValue() > preview.getMaxDamage()) {
            warnings.add(Component.translatable("miapi.ui.craft.warning.durability_negative"));
            ok = false;
        }
        result.getFirst().forEach((property, fine) -> {
            if (!fine) {
                Component w = property.getWarning();
                if (w != null && !w.getString().isEmpty()) {
                    warnings.add(w);
                }
            }
        });
        return Pair.of(ok, warnings);
    }

    /** The material counters Truly Modular keeps for its own panel: [have, need], valid after {@link #check}. */
    public static double[] materialCount() {
        AllowedMaterial m = AllowedMaterial.property;
        return new double[]{m.materialCostClient, m.materialRequirementClient};
    }

    /** Sends the craft as Truly Modular's own screen does. The server checks everything again before taking items. */
    public boolean craft(Job job) {
        Pair<Boolean, List<Component>> check = check(job);
        if (!check.getFirst()) {
            return false;
        }
        job.ctx.craft(job.payload());
        return true;
    }

    /** Sends any edit option's payload for a part (used by Skins). */
    public void sendEdit(String key, EditOption option, PartNode part, FriendlyByteBuf payload) {
        new Ctx(key, option, part.slot(), part.instance(), item()).craft(payload);
    }

    // ---- Skins ----

    /** One skin a part can wear. {@code key} "" is the part's own look. */
    public record SkinChoice(String key, Component name, boolean allowed, List<Component> reasons,
                             @Nullable Component description) {
    }

    public List<SkinChoice> skinChoices(PartNode part) {
        List<SkinChoice> out = new ArrayList<>();
        if (part.instance() == null) {
            return out;
        }
        out.add(new SkinChoice("", Component.translatable("workbenchsteps.skin.default"), true, List.of(), null));
        Map<String, Skin> skins = SkinOptions.skins.get(part.instance().module);
        if (skins == null) {
            return out;
        }
        skins.values().stream().sorted(Comparator.comparing(s -> s.path)).forEach(skin -> {
            String[] bits = skin.path.split("/");
            Component name = StatResolver.translateAndResolve("miapi.skin.name." + bits[bits.length - 1], part.instance());
            List<Component> reasons = new ArrayList<>();
            boolean allowed = skin.condition == null || skin.condition.isAllowed(new ConditionManager.ModuleConditionContext(
                    part.instance(), null, Minecraft.getInstance().player, part.instance().getProperties(), reasons));
            out.add(new SkinChoice(skin.path, name, allowed, reasons, skin.hoverDescription));
        });
        return out;
    }

    public static String currentSkin(PartNode part) {
        return part.instance() == null ? "" : part.instance().moduleData.getOrDefault("skin", "");
    }

    /** The item wearing this skin. Works on a fresh copy, as the server does, so the parts tree is untouched. */
    public ItemStack previewSkin(PartNode part, String skin) {
        EditOption option = RegistryInventory.editOptions.get("skin");
        if (option == null || part.instance() == null) {
            return ItemStack.EMPTY;
        }
        try {
            ItemStack stack = item();
            List<Integer> position = new ArrayList<>();
            for (int i : part.position()) {
                position.add(i);
            }
            ModuleInstance current = ItemModule.getModules(stack).getPosition(position).copy();
            Ctx ctx = new Ctx("skin", option, part.slot(), current, stack);
            ItemStack out = option.preview(EditPackets.skin(skin), ctx);
            return out == null ? ItemStack.EMPTY : out;
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    public void applySkin(PartNode part, String skin) {
        EditOption option = RegistryInventory.editOptions.get("skin");
        if (option != null) {
            new Ctx("skin", option, part.slot(), part.instance(), item()).craft(EditPackets.skin(skin));
        }
    }

    public Ctx context(String key, EditOption option, PartNode part) {
        return new Ctx(key, option, part.slot(), part.instance(), item());
    }

    /** The context Truly Modular's edit options expect; its craft() sends the menu's edit packet. */
    public final class Ctx implements EditOption.EditContext {
        private final String key;
        private final EditOption option;
        private final ModuleSlot slot;
        @Nullable private final ModuleInstance instance;
        private final ItemStack stack;

        Ctx(String key, EditOption option, ModuleSlot slot, @Nullable ModuleInstance instance, ItemStack stack) {
            this.key = key;
            this.option = option;
            this.slot = slot;
            this.instance = instance;
            this.stack = stack;
        }

        @Override
        public void craft(FriendlyByteBuf payload) {
            Networking.sendC2S(menu.editPacketID, EditPackets.edit(key, EditPackets.position(instance, slot), payload));
        }

        @Override
        public void preview(FriendlyByteBuf payload) {
            // Previews are asked for directly (Workbench.preview), not pushed.
        }

        @Override
        public ModuleSlot getSlot() {
            return slot;
        }

        @Override
        public ItemStack getItemstack() {
            return stack;
        }

        @Nullable
        @Override
        public ModuleInstance getInstance() {
            return instance;
        }

        @Nullable
        @Override
        public Player getPlayer() {
            return Minecraft.getInstance().player;
        }

        @Nullable
        @Override
        public ModularWorkBenchEntity getWorkbench() {
            return menu.blockEntity;
        }

        @Override
        public Container getLinkedInventory() {
            return menu.inventory;
        }

        @Override
        public CraftingScreenHandler getScreenHandler() {
            return menu;
        }

        @Override
        public void addSlot(Slot s) {
            menu.addSlotByClient(s);
        }

        @Override
        public void removeSlot(Slot s) {
            menu.removeSlotByClient(s);
        }

        public EditOption option() {
            return option;
        }
    }
}
