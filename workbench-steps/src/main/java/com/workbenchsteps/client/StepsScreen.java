package com.workbenchsteps.client;

import com.mojang.datafixers.util.Pair;
import com.workbenchsteps.WorkbenchSteps;
import com.workbenchsteps.client.RowList.Row;
import com.workbenchsteps.client.Workbench.CreateChoice;
import com.workbenchsteps.client.Workbench.EditChoice;
import com.workbenchsteps.client.Workbench.Job;
import com.workbenchsteps.client.Workbench.PartNode;
import com.workbenchsteps.client.Workbench.ReplaceChoice;
import com.workbenchsteps.client.Workbench.SkinChoice;
import com.workbenchsteps.flow.OptionFilter;
import com.workbenchsteps.flow.StatDiff;
import com.workbenchsteps.flow.Step;
import com.workbenchsteps.flow.StepFlow;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import smartin.miapi.client.gui.crafting.CraftingScreen;
import smartin.miapi.client.gui.crafting.CraftingScreenHandler;

/**
 * The step-by-step workbench screen: 1 pick the item, 2 pick a part and what to do with it, 3 pick what it becomes,
 * 4 put in materials and craft. It fills the window; slot coordinates are screen coordinates (leftPos/topPos 0).
 */
public class StepsScreen extends AbstractContainerScreen<CraftingScreenHandler> {
    /** Menu slot indices of Truly Modular's workbench: 0-26 inventory, 27-35 hotbar, 36 the item, 37-41 armour/offhand. */
    static final int ITEM_SLOT = 36;
    static final int HIDDEN = -10000;

    static final int MARGIN = 8;
    static final int HEADER = 18;
    static final int LEFT_W = 132;
    static final int PREVIEW_H = 80;
    static final int BTN_H = 14;
    /** Ticks to wait for the server to change the item after a craft before saying it failed. */
    static final int CRAFT_TIMEOUT = 40;

    private final Workbench wb;
    private final Inventory playerInventory;
    private final StepFlow<PartNode, ReplaceChoice> flow = new StepFlow<>();

    private final RowList<PartNode> partList = new RowList<>();
    private final RowList<ReplaceChoice> optionList = new RowList<>();
    private final RowList<SkinChoice> skinList = new RowList<>();
    private final RowList<CreateChoice> createList = new RowList<>();
    private EditBox search;

    private boolean started;
    private ItemStack lastItem = ItemStack.EMPTY;
    private List<EditChoice> actions = new ArrayList<>();
    private List<ReplaceChoice> allOptions = new ArrayList<>();
    private List<SkinChoice> allSkins = new ArrayList<>();
    /** "replace", "cosmetic" or "skin": what step 3 is choosing. */
    private String action = "replace";
    private SkinChoice skin;

    /** Step 4 (or the create panel in step 1). */
    private Job job;
    private CreateChoice creating;
    private boolean canCraft;
    private List<Component> warnings = List.of();
    private double[] materialCount = {0, 0};
    private int awaitingCraft = -1;
    private Component message = Component.empty();
    private Component doneText = Component.empty();
    private boolean openingOriginal;
    /** Where Truly Modular put each slot, so its own screen gets them back. */
    private final int[][] originalSlots;

    private final Map<Object, ItemStack> previews = new HashMap<>();
    private Object statsFor;
    private boolean statsFresh;
    private List<StatDiff> stats = List.of();

    private final List<Button> buttons = new ArrayList<>();

    private record Button(int x, int y, int w, int h, Runnable action, boolean enabled) {
        boolean over(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public StepsScreen(CraftingScreenHandler menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("workbenchsteps.title"));
        this.wb = new Workbench(menu);
        this.playerInventory = inventory;
        this.originalSlots = new int[menu.slots.size()][];
        for (int i = 0; i < originalSlots.length; i++) {
            originalSlots[i] = new int[]{menu.slots.get(i).x, menu.slots.get(i).y};
        }
        partList.setEmptyText(Component.translatable("workbenchsteps.parts.none"));
        optionList.setEmptyText(Component.translatable("workbenchsteps.options.none"));
        skinList.setEmptyText(Component.translatable("workbenchsteps.skins.none"));
        createList.setEmptyText(Component.translatable("workbenchsteps.create.none"));
        partList.onPick(this::pickPart);
        optionList.onPick(this::pickOption);
        skinList.onPick(s -> {
            skin = s;
            invalidateStats();
        });
        createList.onPick(this::pickCreate);
    }

    // ---- Layout ----

    private int contentX() {
        return MARGIN + LEFT_W + 8;
    }

    private int contentW() {
        return this.width - MARGIN - contentX();
    }

    private int contentY() {
        return HEADER + 24;
    }

    private int partListW() {
        return Math.min(170, contentW() - 96);
    }

    private int invX() {
        return this.width - MARGIN - 9 * 18 + 1;
    }

    private int invY() {
        return this.height - MARGIN - 4 * 18 - 3;
    }

    @Override
    protected void init() {
        this.imageWidth = this.width;
        this.imageHeight = this.height;
        super.init();
        this.leftPos = 0;
        this.topPos = 0;
        String query = search == null ? "" : search.getValue();
        search = new EditBox(this.font, contentX() + 4, contentY() + 3, contentW() - 8, 10,
                Component.translatable("workbenchsteps.search"));
        search.setBordered(false);
        search.setTextColor(Theme.TEXT);
        search.setMaxLength(64);
        search.setValue(query);
        search.setResponder(q -> applyFilter());
        search.setHint(Component.translatable("workbenchsteps.search").withStyle(s -> s.withColor(0x6E6875)));
        if (!started) {
            started = true;
            lastItem = this.menu.inventory.getItem(0).copy();
            flow.setItemPresent(!lastItem.isEmpty());
            refreshItem();
        }
        layout();
    }

    /** Sets the bounds of every list and puts every slot where this step wants it, or off-screen. */
    private void layout() {
        int cx = contentX();
        int cy = contentY();
        int cw = contentW();
        partList.setBounds(cx, cy, partListW(), this.height - MARGIN - cy);
        optionList.setBounds(cx, cy + 18, cw, this.height - MARGIN - cy - 18);
        skinList.setBounds(cx, cy + 18, cw, this.height - MARGIN - cy - 18);
        createList.setBounds(cx, cy + 34, invX() - 8 - cx, this.height - MARGIN - cy - 34);

        for (Slot slot : this.menu.slots) {
            slot.x = HIDDEN;
            slot.y = HIDDEN;
        }
        Slot item = this.menu.slots.get(ITEM_SLOT);
        item.x = MARGIN + 4;
        item.y = HEADER + 10;
        if (showsInventory()) {
            placeInventory(invX(), invY());
        }
        int i = 0;
        for (Slot s : wb.materialSlots()) {
            s.x = cx + 2 + i * 26;
            s.y = materialSlotY();
            i++;
        }
    }

    /** What step 4 says the job needs: "Needs 2 × metal", or that it needs nothing. */
    private Component needsText() {
        String cost = job == null ? null : Workbench.cost(job.module);
        return cost == null ? Component.translatable("workbenchsteps.materials.free")
                : Component.translatable("workbenchsteps.materials.needs", cost.replace("/", ", "));
    }

    private int materialsTextW() {
        return contentW();
    }

    /** The material slots sit under the "Needs …" line, however many lines it wraps to. */
    private int materialSlotY() {
        return contentY() + this.font.split(needsText(), materialsTextW()).size() * 10 + 4;
    }

    private boolean showsInventory() {
        return flow.step() == Step.ITEM || flow.step() == Step.MATERIALS;
    }

    /** Places the 27 inventory slots and the hotbar under them, with the top-left slot's item at (x, y). */
    protected void placeInventory(int x, int y) {
        for (int i = 0; i < 27; i++) {
            Slot s = this.menu.slots.get(i);
            s.x = x + (i % 9) * 18;
            s.y = y + (i / 9) * 18;
        }
        for (int i = 0; i < 9; i++) {
            Slot s = this.menu.slots.get(27 + i);
            s.x = x + i * 18;
            s.y = y + 3 * 18 + 4;
        }
    }

    // ---- State changes ----

    private void invalidateStats() {
        statsFresh = false;
    }

    /** The item changed: rebuild the parts tree and forget previews made for the old item. */
    private void refreshItem() {
        previews.clear();
        invalidateStats();
        List<PartNode> parts = wb.hasModularItem() ? wb.parts() : new ArrayList<>();
        List<Row<PartNode>> rows = new ArrayList<>();
        for (PartNode p : parts) {
            Component label = p.cosmetic() ? Component.literal("✦ ").append(p.label()) : p.label();
            if (p.instance() == null) {
                label = Component.literal("(").append(label).append(")");
            }
            Component note = p.material() != null ? p.material() : Component.empty();
            rows.add(new Row<>(p, label, p.depth(), note, Theme.MUTED, true));
        }
        partList.setRows(rows);
        partList.select(null);
        actions = new ArrayList<>();
        List<Row<CreateChoice>> creates = new ArrayList<>();
        for (CreateChoice c : wb.createChoices()) {
            creates.add(Row.of(c, c.name()));
        }
        createList.setRows(creates);
        createList.select(null);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        ItemStack now = this.menu.inventory.getItem(0);
        if (!ItemStack.matches(now, lastItem)) {
            lastItem = now.copy();
            onItemChanged();
        }
        if (awaitingCraft >= 0 && ++awaitingCraft > CRAFT_TIMEOUT) {
            awaitingCraft = -1;
            message = Component.translatable("workbenchsteps.craft.failed");
        }
        if (job != null && awaitingCraft < 0) {
            Pair<Boolean, List<Component>> check = wb.check(job);
            canCraft = check.getFirst();
            warnings = check.getSecond();
            materialCount = Workbench.materialCount();
            // The materials change the result (a diamond blade is not an iron one), so re-preview every tick.
            previews.remove(job);
            invalidateStats();
        }
    }

    private void onItemChanged() {
        boolean present = !lastItem.isEmpty();
        Step before = flow.step();
        if (awaitingCraft >= 0) {
            awaitingCraft = -1;
            closeJob();
            flow.setItemPresent(present);
            flow.crafted();
        } else {
            closeJob();
            flow.setItemPresent(present);
            if (present && (before == Step.OPTION || before == Step.MATERIALS || before == Step.DONE)) {
                flow.changeAnotherPart();
            }
        }
        refreshItem();
        layout();
    }

    private void closeJob() {
        wb.closeMaterialSlots();
        job = null;
        creating = null;
        canCraft = false;
        warnings = List.of();
        message = Component.empty();
        invalidateStats();
    }

    private void pickPart(PartNode part) {
        flow.choosePart(part);
        actions = wb.editChoices(part);
        invalidateStats();
    }

    private void startAction(EditChoice choice) {
        PartNode part = flow.part();
        if (part == null) {
            return;
        }
        switch (choice.key()) {
            case "replace", "cosmetic" -> {
                action = choice.key();
                allOptions = wb.replaceChoices(part);
                optionList.select(null);
                optionList.resetScroll();
            }
            case "skin" -> {
                action = "skin";
                allSkins = wb.skinChoices(part);
                String current = Workbench.currentSkin(part);
                skin = allSkins.stream().filter(s -> s.key().equals(current)).findFirst().orElse(null);
                skinList.select(skin);
                skinList.resetScroll();
            }
            default -> {
                openOriginal();
                return;
            }
        }
        search.setValue("");
        search.setFocused(false);
        applyFilter();
        flow.next();
        message = Component.empty();
        invalidateStats();
        layout();
    }

    private void pickOption(ReplaceChoice choice) {
        flow.chooseOption(choice);
        invalidateStats();
    }

    private void applyFilter() {
        String q = search == null ? "" : search.getValue();
        List<Row<ReplaceChoice>> rows = new ArrayList<>();
        for (ReplaceChoice c : OptionFilter.filter(allOptions, x -> x.name().getString(), q)) {
            Component note = !c.allowed() ? Component.translatable("workbenchsteps.option.locked")
                    : c.cost() != null
                    ? Component.translatable("workbenchsteps.option.cost", Workbench.costAmount(c.module()))
                    : Component.empty();
            rows.add(new Row<>(c, c.name(), 0, note, c.allowed() ? Theme.MUTED : Theme.BAD, c.allowed()));
        }
        optionList.setRows(rows);
        List<Row<SkinChoice>> skinRows = new ArrayList<>();
        for (SkinChoice s : OptionFilter.filter(allSkins, x -> x.name().getString(), q)) {
            boolean worn = flow.part() != null && s.key().equals(Workbench.currentSkin(flow.part()));
            Component note = !s.allowed() ? Component.translatable("workbenchsteps.option.locked")
                    : worn ? Component.translatable("workbenchsteps.skin.worn") : Component.empty();
            skinRows.add(new Row<>(s, s.name(), 0, note, s.allowed() ? Theme.GOOD : Theme.BAD, s.allowed()));
        }
        skinList.setRows(skinRows);
    }

    private void goNext() {
        if (flow.step() == Step.OPTION && "skin".equals(action)) {
            if (skin != null && flow.part() != null && awaitingCraft < 0) {
                wb.applySkin(flow.part(), skin.key());
                doneText = Component.translatable("workbenchsteps.done.skin", flow.part().label(), skin.name());
                awaitingCraft = 0;
                message = Component.translatable("workbenchsteps.craft.waiting");
            }
            return;
        }
        if (!flow.canNext()) {
            return;
        }
        flow.next();
        if (flow.step() == Step.MATERIALS) {
            openJob(wb.replaceJob(flow.part(), flow.option()));
        }
        layout();
    }

    private void openJob(Job newJob) {
        closeJob();
        job = newJob;
        wb.openMaterialSlots(job, 0, 0);
        layout();
    }

    private void goBack() {
        if (awaitingCraft >= 0) {
            return;
        }
        if (flow.step() == Step.MATERIALS) {
            closeJob();
        }
        if (flow.canBack()) {
            flow.back();
        }
        message = Component.empty();
        invalidateStats();
        layout();
    }

    private void pickCreate(CreateChoice choice) {
        openJob(wb.createJob(choice));
        creating = choice;
    }

    private void cancelCreate() {
        closeJob();
        layout();
    }

    private void craft() {
        if (job == null || awaitingCraft >= 0) {
            return;
        }
        Component what = creating != null ? creating.name()
                : flow.option() != null ? flow.option().name() : Component.empty();
        if (wb.craft(job)) {
            doneText = creating != null
                    ? Component.translatable("workbenchsteps.done.create", what)
                    : Component.translatable("workbenchsteps.done.replace", flow.part().label(), what);
            awaitingCraft = 0;
            message = Component.translatable("workbenchsteps.craft.waiting");
        }
    }

    private void changeAnotherPart() {
        flow.changeAnotherPart();
        refreshItem();
        layout();
    }

    /** Another mod's edit option: hand over to Truly Modular's own screen, which knows how to draw it. */
    private void openOriginal() {
        closeJob();
        openingOriginal = true;
        for (int i = 0; i < originalSlots.length; i++) {
            this.menu.slots.get(i).x = originalSlots[i][0];
            this.menu.slots.get(i).y = originalSlots[i][1];
        }
        WorkbenchSteps.openOriginalOnce();
        this.minecraft.setScreen(new CraftingScreen(this.menu, this.playerInventory, Component.empty()));
    }

    @Override
    public void removed() {
        // Handing the same open menu to Truly Modular's screen must not close it.
        if (!openingOriginal) {
            super.removed();
        }
    }

    // ---- Previews ----

    /** What is being looked at right now: the hovered or picked option, skin, or the job in step 4. */
    private Object previewTarget(int mx, int my) {
        if (flow.step() == Step.OPTION) {
            if ("skin".equals(action)) {
                Row<SkinChoice> hover = skinList.rowAt(mx, my);
                return hover != null ? hover.value() : skin;
            }
            Row<ReplaceChoice> hover = optionList.rowAt(mx, my);
            return hover != null ? hover.value() : flow.option();
        }
        if (flow.step() == Step.MATERIALS || flow.step() == Step.ITEM) {
            return job;
        }
        return null;
    }

    private ItemStack previewOf(Object target) {
        if (target == null) {
            return ItemStack.EMPTY;
        }
        return previews.computeIfAbsent(target, t -> {
            if (t instanceof ReplaceChoice c && flow.part() != null) {
                return wb.preview(wb.replaceJob(flow.part(), c));
            }
            if (t instanceof SkinChoice s && flow.part() != null) {
                return wb.previewSkin(flow.part(), s.key());
            }
            if (t instanceof Job j) {
                return wb.preview(j);
            }
            return ItemStack.EMPTY;
        });
    }

    // ---- Drawing ----

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderHoverText(g, mouseX, mouseY);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        buttons.clear();
        g.fill(0, 0, this.width, this.height, Theme.BG);
        g.fill(0, 0, this.width, HEADER, Theme.PANEL);
        g.fill(0, HEADER - 1, this.width, HEADER, Theme.BORDER);
        g.drawString(this.font, this.title, MARGIN, 5, Theme.ACCENT, false);
        renderChips(g);

        Object target = previewTarget(mx, my);
        ItemStack base = wb.item();
        ItemStack after = previewOf(target);
        renderPreview(g, after.isEmpty() ? base : after);
        if (!statsFresh || !Objects.equals(statsFor, target)) {
            statsFor = target;
            statsFresh = true;
            stats = Workbench.stats(base, after);
        }
        renderStats(g, after.isEmpty() || base.isEmpty());

        switch (flow.step()) {
            case ITEM -> renderItemStep(g, mx, my);
            case PART -> renderPartStep(g, mx, my);
            case OPTION -> renderOptionStep(g, mx, my, partialTick);
            case MATERIALS -> renderMaterialsStep(g, mx, my);
            case DONE -> renderDoneStep(g, mx, my);
        }

        for (Slot slot : this.menu.slots) {
            if (slot.x > HIDDEN && slot.isActive()) {
                Theme.slot(g, slot.x - 1, slot.y - 1);
            }
        }
    }

    private void renderChips(GuiGraphics g) {
        String[] keys = {"item", "part", "change", "craft"};
        int current = flow.step() == Step.DONE ? 4 : flow.step().ordinal();
        int x = this.width - MARGIN;
        for (int i = keys.length - 1; i >= 0; i--) {
            Component label = Component.literal((i + 1) + " ")
                    .append(Component.translatable("workbenchsteps.step." + keys[i]));
            int w = this.font.width(label) + 8;
            x -= w;
            int fill = i == current ? Theme.ROW_SELECTED : i < current ? Theme.DONE : Theme.ROW;
            int border = i == current ? Theme.ACCENT : Theme.BORDER;
            Theme.box(g, x, 3, w, 12, fill, border);
            int color = i == current ? Theme.ACCENT : i < current ? Theme.GOOD : Theme.MUTED;
            g.drawString(this.font, label, x + 4, 5, color, false);
            x -= 3;
        }
    }

    private void renderPreview(GuiGraphics g, ItemStack stack) {
        int x = MARGIN;
        int y = HEADER + 6;
        Theme.panel(g, x, y, LEFT_W, PREVIEW_H);
        if (!stack.isEmpty()) {
            // Some skins are far bigger than a normal item; keep them inside the box.
            g.enableScissor(x + 1, y + 1, x + LEFT_W - 1, y + PREVIEW_H - 13);
            g.pose().pushPose();
            g.pose().translate(x + LEFT_W / 2f - 24 + 8, y + PREVIEW_H / 2f - 30, 100);
            g.pose().scale(3, 3, 1);
            g.renderItem(stack, 0, 0);
            g.pose().popPose();
            g.disableScissor();
            String s = this.font.plainSubstrByWidth(stack.getHoverName().getString(), LEFT_W - 8);
            g.drawString(this.font, s, x + (LEFT_W - this.font.width(s)) / 2, y + PREVIEW_H - 11, Theme.TEXT, false);
        } else {
            g.drawCenteredString(this.font, Component.translatable("workbenchsteps.preview.empty"), x + LEFT_W / 2 + 8,
                    y + PREVIEW_H / 2 - 4, Theme.MUTED);
        }
    }

    private void renderStats(GuiGraphics g, boolean noCompare) {
        int x = MARGIN;
        int y = HEADER + 6 + PREVIEW_H + 4;
        int h = this.height - MARGIN - y;
        Theme.panel(g, x, y, LEFT_W, h);
        g.drawString(this.font, Component.translatable(noCompare ? "workbenchsteps.stats" : "workbenchsteps.stats.compare"),
                x + 4, y + 4, Theme.ACCENT, false);
        List<StatDiff> sorted = new ArrayList<>();
        stats.stream().filter(StatDiff::changed).forEach(sorted::add);
        stats.stream().filter(d -> !d.changed()).forEach(sorted::add);
        int ry = y + 16;
        for (StatDiff d : sorted) {
            if (ry + 9 > y + h - 2) {
                break;
            }
            String value = d.changed()
                    ? StatDiff.format(d.before()) + " → " + StatDiff.format(d.after())
                    : StatDiff.format(d.after());
            int color = !d.changed() ? Theme.MUTED : d.direction() > 0 ? Theme.GOOD : Theme.BAD;
            int vw = this.font.width(value);
            String name = this.font.plainSubstrByWidth(d.name(), LEFT_W - 12 - vw);
            g.drawString(this.font, name, x + 4, ry, d.changed() ? Theme.TEXT : Theme.MUTED, false);
            g.drawString(this.font, value, x + LEFT_W - 4 - vw, ry, color, false);
            ry += 10;
        }
        if (sorted.isEmpty()) {
            g.drawString(this.font, Component.translatable("workbenchsteps.stats.none"), x + 4, ry, Theme.MUTED, false);
        }
    }

    /** The step title on the left of the content area, with Back and Next buttons on the right. */
    private void renderTitleRow(GuiGraphics g, Component title, int mx, int my, boolean back, Component next,
                                boolean nextEnabled, Runnable onNext) {
        int x = contentX();
        int y = HEADER + 6;
        int bx = this.width - MARGIN;
        if (next != null) {
            int w = this.font.width(next) + 14;
            bx -= w;
            button(g, bx, y, w, next, true, nextEnabled, mx, my, onNext);
            bx -= 4;
        }
        if (back) {
            Component label = Component.translatable("workbenchsteps.back");
            int w = this.font.width(label) + 14;
            bx -= w;
            button(g, bx, y, w, label, false, awaitingCraft < 0, mx, my, this::goBack);
        }
        String t = this.font.plainSubstrByWidth(title.getString(), bx - 6 - x);
        g.drawString(this.font, t, x, y + 3, Theme.TEXT, false);
    }

    private void button(GuiGraphics g, int x, int y, int w, Component label, boolean primary, boolean enabled, int mx,
                        int my, Runnable action) {
        Button b = new Button(x, y, w, BTN_H, action, enabled);
        Theme.button(g, x, y, w, BTN_H, label, primary, enabled, enabled && b.over(mx, my));
        buttons.add(b);
    }

    /** Draws wrapped text and returns the y under it. With no GuiGraphics it only measures. */
    private int paragraph(GuiGraphics g, Component text, int x, int y, int w, int color) {
        for (FormattedCharSequence line : this.font.split(text, w)) {
            if (g != null) g.drawString(this.font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private void renderItemStep(GuiGraphics g, int mx, int my) {
        int x = contentX();
        int y = contentY();
        if (creating != null && job != null) {
            Component craft = Component.translatable("workbenchsteps.craft");
            renderTitleRow(g, Component.translatable("workbenchsteps.create.title", creating.name()), mx, my, false,
                    craft, canCraft && awaitingCraft < 0, this::craft);
            Component cancel = Component.translatable("workbenchsteps.cancel");
            int cw = this.font.width(cancel) + 14;
            int cx = this.width - MARGIN - (this.font.width(craft) + 14) - 4 - cw;
            button(g, cx, HEADER + 6, cw, cancel, false, awaitingCraft < 0, mx, my, this::cancelCreate);
            renderMaterialsBody(g, x, y, contentW());
            return;
        }
        renderTitleRow(g, Component.translatable("workbenchsteps.item.title"), mx, my, false, null, false, null);
        paragraph(g, Component.translatable("workbenchsteps.item.hint"), x, y, contentW(), Theme.MUTED);
        g.drawString(this.font, Component.translatable("workbenchsteps.create.list"), x, y + 24, Theme.ACCENT, false);
        createList.render(g, mx, my);
    }

    private void renderPartStep(GuiGraphics g, int mx, int my) {
        renderTitleRow(g, Component.translatable("workbenchsteps.part.title"), mx, my, false, null, false, null);
        partList.render(g, mx, my);
        int ax = contentX() + partListW() + 8;
        int aw = this.width - MARGIN - ax;
        int ay = contentY();
        PartNode part = flow.part();
        if (part == null) {
            paragraph(g, Component.translatable("workbenchsteps.part.hint"), ax, ay, aw, Theme.MUTED);
            return;
        }
        g.drawString(this.font, this.font.plainSubstrByWidth(part.label().getString(), aw), ax, ay, Theme.ACCENT, false);
        ay += 12;
        if (actions.isEmpty()) {
            paragraph(g, Component.translatable("workbenchsteps.part.noactions"), ax, ay, aw, Theme.MUTED);
        }
        for (EditChoice c : actions) {
            button(g, ax, ay, aw, c.label(), "replace".equals(c.key()) || "cosmetic".equals(c.key()), true, mx, my,
                    () -> startAction(c));
            ay += BTN_H + 4;
        }
    }

    private void renderOptionStep(GuiGraphics g, int mx, int my, float pt) {
        boolean skins = "skin".equals(action);
        PartNode part = flow.part();
        Component partName = part == null ? Component.empty() : part.label();
        Component title = awaitingCraft >= 0 || !message.getString().isEmpty() ? message
                : Component.translatable(skins ? "workbenchsteps.skin.title" : "workbenchsteps.option.title", partName);
        Component next = Component.translatable(skins ? "workbenchsteps.skin.apply" : "workbenchsteps.next");
        boolean enabled = skins
                ? skin != null && part != null && !skin.key().equals(Workbench.currentSkin(part)) && awaitingCraft < 0
                : flow.canNext();
        renderTitleRow(g, title, mx, my, true, next, enabled, this::goNext);
        int x = contentX();
        int y = contentY();
        Theme.box(g, x - 1, y - 1, contentW() + 2, 16, Theme.BG, search.isFocused() ? Theme.ACCENT : Theme.BORDER);
        search.render(g, mx, my, pt);
        if (skins) {
            skinList.render(g, mx, my);
        } else {
            optionList.render(g, mx, my);
        }
    }

    private void renderMaterialsStep(GuiGraphics g, int mx, int my) {
        ReplaceChoice option = flow.option();
        Component title = Component.translatable("workbenchsteps.materials.title",
                option == null ? Component.empty() : option.name());
        renderTitleRow(g, title, mx, my, true, Component.translatable("workbenchsteps.craft"),
                canCraft && awaitingCraft < 0, this::craft);
        renderMaterialsBody(g, contentX(), contentY(), contentW());
    }

    /**
     * The material slots, how much is in them against what is needed, and why it can't be crafted yet. Returns the y
     * under it; with no GuiGraphics it only measures.
     */
    private int renderMaterialsBody(GuiGraphics g, int x, int y, int w) {
        paragraph(g, needsText(), x, y, w, Theme.TEXT);
        List<? extends Slot> slots = wb.materialSlots();
        int wy = materialSlotY();
        if (!slots.isEmpty()) {
            Slot last = slots.get(slots.size() - 1);
            if (g != null && materialCount[1] > 0) {
                boolean enough = materialCount[0] >= materialCount[1];
                Component count = Component.translatable("workbenchsteps.materials.count",
                        StatDiff.format(materialCount[0]), StatDiff.format(materialCount[1]));
                g.drawString(this.font, count, last.x + 24, last.y + 5, enough ? Theme.GOOD : Theme.BAD, false);
            }
            wy = paragraph(g, Component.translatable("workbenchsteps.materials.safe"), x, last.y + 22, w,
                    Theme.MUTED) + 4;
        }
        if (!message.getString().isEmpty()) {
            if (g != null) g.drawString(this.font, message, x, wy, Theme.ACCENT, false);
            wy += 12;
        }
        for (Component warning : warnings) {
            for (FormattedCharSequence line : this.font.split(warning, w)) {
                if (wy > invY() - 12) {
                    return wy;
                }
                if (g != null) g.drawString(this.font, line, x, wy, Theme.BAD, false);
                wy += 10;
            }
        }
        return wy;
    }

    /**
     * For Deep Pockets (which hides the 27 inventory slots and shows its storage there): the empty space above the
     * hotbar, from under this step's text down to the hotbar, so its panel can use it. Null on steps without the
     * inventory. Screen coordinates {x0, y0, x1, y1}.
     */
    public int[] deepPocketsArea() {
        if (!showsInventory()) {
            return null;
        }
        int top;
        if (flow.step() == Step.ITEM && creating == null) {
            top = Math.max(contentY() + 24,
                    paragraph(null, Component.translatable("workbenchsteps.item.hint"), contentX(), contentY(), contentW(), 0) + 4);
        } else {
            top = renderMaterialsBody(null, contentX(), contentY(), contentW()) + 4;
        }
        top = Math.min(top, invY() - 1);
        return new int[]{invX() - 1, top, invX() + 8 * 18 + 17, invY() + 2 * 18 + 17};
    }

    private void renderDoneStep(GuiGraphics g, int mx, int my) {
        renderTitleRow(g, Component.translatable("workbenchsteps.done.title"), mx, my, false, null, false, null);
        int x = contentX();
        int y = contentY();
        Theme.box(g, x, y, contentW(), 24, Theme.DONE, Theme.GOOD);
        g.drawString(this.font, this.font.plainSubstrByWidth(doneText.getString(), contentW() - 10), x + 6, y + 8,
                Theme.GOOD, false);
        Component another = Component.translatable("workbenchsteps.done.another");
        Component finish = Component.translatable("workbenchsteps.done.finish");
        int w1 = this.font.width(another) + 14;
        button(g, x, y + 32, w1, another, true, true, mx, my, this::changeAnotherPart);
        button(g, x + w1 + 6, y + 32, this.font.width(finish) + 14, finish, false, true, mx, my, this::onClose);
    }

    /** Why an option or skin can't be picked, or what a skin is. */
    private void renderHoverText(GuiGraphics g, int mx, int my) {
        if (flow.step() != Step.OPTION) {
            return;
        }
        if (!"skin".equals(action)) {
            Row<ReplaceChoice> row = optionList.rowAt(mx, my);
            if (row != null && !row.value().allowed() && !row.value().reasons().isEmpty()) {
                g.renderComponentTooltip(this.font, row.value().reasons(), mx, my);
            }
            return;
        }
        Row<SkinChoice> row = skinList.rowAt(mx, my);
        if (row == null) {
            return;
        }
        if (!row.value().allowed() && !row.value().reasons().isEmpty()) {
            g.renderComponentTooltip(this.font, row.value().reasons(), mx, my);
        } else if (row.value().description() != null && !row.value().description().getString().isEmpty()) {
            g.renderTooltip(this.font, row.value().description(), mx, my);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Titles are drawn in renderBg.
    }

    // ---- Input ----

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (Button b : List.copyOf(buttons)) {
                if (b.over(mx, my)) {
                    if (b.enabled()) {
                        b.action().run();
                    }
                    return true;
                }
            }
            switch (flow.step()) {
                case ITEM -> {
                    if (creating == null && createList.mouseClicked(mx, my)) {
                        return true;
                    }
                }
                case PART -> {
                    if (partList.mouseClicked(mx, my)) {
                        return true;
                    }
                }
                case OPTION -> {
                    boolean onSearch = search.isMouseOver(mx, my);
                    search.setFocused(onSearch);
                    if (onSearch) {
                        search.mouseClicked(mx, my, button);
                        return true;
                    }
                    RowList<?> list = "skin".equals(action) ? skinList : optionList;
                    if (list.mouseClicked(mx, my)) {
                        return true;
                    }
                }
                default -> {
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        boolean used = switch (flow.step()) {
            case ITEM -> createList.mouseScrolled(mx, my, delta);
            case PART -> partList.mouseScrolled(mx, my, delta);
            case OPTION -> ("skin".equals(action) ? skinList : optionList).mouseScrolled(mx, my, delta);
            default -> false;
        };
        return used || super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (flow.step() == Step.OPTION && search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            search.keyPressed(key, scan, mods);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (flow.step() == Step.OPTION && search.isFocused()) {
            return search.charTyped(c, mods);
        }
        return super.charTyped(c, mods);
    }
}
