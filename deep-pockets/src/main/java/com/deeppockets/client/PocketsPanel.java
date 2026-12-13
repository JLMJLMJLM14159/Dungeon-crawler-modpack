package com.deeppockets.client;

import com.deeppockets.ClientPockets;
import com.deeppockets.Storage;
import com.deeppockets.core.Routes.Section;
import com.deeppockets.core.StackList;
import com.deeppockets.net.ClickPacket;
import com.deeppockets.net.Net;
import com.deeppockets.net.StorePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The storage panel shown next to every screen that has the player's inventory in it (the inventory, chests, crafting
 * tables, the Truly Modular workbench, ...). Safe on top, Temporary under it; searchable and scrollable.
 */
public final class PocketsPanel {
    private static final int BG = 0xF0141418, EDGE = 0xFF3A3A46, SLOT = 0xFF24242C, SLOT_TEMP = 0xFF3A1E1E,
            HOVER = 0x60FFFFFF, SAFE_TEXT = 0xFFC9C9D6, TEMP_TEXT = 0xFFE06A5A, MUTED = 0xFF8A8A96;

    private static EditBox search;
    private static String query = "";
    private static int scroll;
    private static boolean skipRelease;

    private PocketsPanel() {}

    // ------------------------------------------------------------------ layout

    /**
     * Where the panel goes. Beside the screen if there's room (inside false), else in place of the hidden
     * inventory slots (inside true: a smaller grid without section headings; Temporary cells are still tinted), as on
     * screens that fill the window.
     */
    private record Geo(int x, int y, int w, int h, int cols, int rows, boolean left, boolean inside) {
        int gridX() { return inside ? x + 1 : x + 4; }
        int gridY() { return inside ? y + 15 : y + 20; }
    }

    /** Smallest room beside the screen for the panel: two columns. */
    private static final int MIN_SPACE = 2 * 18 + 14;

    /** One storage slot on screen. */
    private record Cell(Section section, int entry, ItemStack key, int count, long total) {}

    /** A row of the panel: a section heading (cells null) or up to {@code cols} cells. */
    private record Row(Section heading, List<Cell> cells) {}

    private static boolean applies(Screen s) {
        if (!(s instanceof AbstractContainerScreen<?> acs) || s instanceof CreativeModeInventoryScreen) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator()) return false;
        for (Slot slot : acs.getMenu().slots) if (slot.container == mc.player.getInventory()) return true;
        return false;
    }

    private static final java.util.Map<Class<?>, Optional<java.lang.reflect.Method>> AREA = new java.util.HashMap<>();

    /**
     * A screen can say where the panel goes: a public {@code int[] deepPocketsArea()} returning {x0, y0, x1, y1} in
     * screen coordinates (or null for the default). Workbench Steps does, to give it the space above its inventory.
     */
    private static int[] area(AbstractContainerScreen<?> s) {
        java.lang.reflect.Method m = AREA.computeIfAbsent(s.getClass(), c -> {
            try {
                java.lang.reflect.Method found = c.getMethod("deepPocketsArea");
                return found.getReturnType() == int[].class ? Optional.of(found) : Optional.empty();
            } catch (NoSuchMethodException ex) {
                return Optional.empty();
            }
        }).orElse(null);
        if (m == null) return null;
        try {
            int[] a = (int[]) m.invoke(s);
            return a != null && a.length == 4 && a[2] > a[0] && a[3] > a[1] ? a : null;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return null;
        }
    }

    private static Geo geo(AbstractContainerScreen<?> s) {
        int[] area = area(s);
        if (area != null) {
            int w = area[2] - area[0], h = area[3] - area[1];
            return new Geo(area[0], area[1], w, h, Math.max(1, (w - 6) / 18), Math.max(1, (h - 16) / 18), false, true);
        }
        int left = s.getGuiLeft(), top = s.getGuiTop(), xs = s.getXSize(), ys = s.getYSize();
        boolean book = s instanceof RecipeUpdateListener r && r.getRecipeBookComponent().isVisible();
        int leftSpace = book ? 0 : left, rightSpace = s.width - (left + xs);
        boolean onLeft = com.deeppockets.core.PanelSide.onLeft(leftSpace - 8, rightSpace - 8, MIN_SPACE);
        int space = (onLeft ? leftSpace : rightSpace) - 8;
        int[] cover = cover(s);
        if (space < MIN_SPACE && cover != null) {
            int w = cover[2] - cover[0], h = cover[3] - cover[1];
            return new Geo(cover[0], cover[1], w, h, Math.max(1, (w - 6) / 18), Math.max(1, (h - 16) / 18), false, true);
        }
        int cols = Math.max(2, Math.min(9, (space - 14) / 18));
        int w = cols * 18 + 14;
        int x = onLeft ? left - 4 - w : left + xs + 4;
        int y = Math.max(2, top);
        int h = Math.min(Math.max(ys, 140), s.height - 2 - y);
        int rows = Math.max(1, (h - 24) / 18);
        return new Geo(x, y, w, h, cols, rows, onLeft, false);
    }

    private static boolean matches(ItemStack k) {
        if (query.isBlank()) return true;
        String q = query.toLowerCase(Locale.ROOT).trim();
        if (q.startsWith("@")) {
            var id = ForgeRegistries.ITEMS.getKey(k.getItem());
            return id != null && id.getNamespace().startsWith(q.substring(1));
        }
        return k.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q);
    }

    private static List<Row> rows(Geo geo) {
        List<Row> rows = new ArrayList<>();
        boolean headings = !geo.inside();
        if (!headings) {   // one grid: Temporary first (tinted), then Safe
            List<Cell> cells = new ArrayList<>(cells(Section.TEMP, ClientPockets.temp));
            cells.addAll(cells(Section.SAFE, ClientPockets.safe));
            addRows(rows, cells, geo.cols());
            return rows;
        }
        rows.add(new Row(Section.SAFE, null));
        addRows(rows, cells(Section.SAFE, ClientPockets.safe), geo.cols());
        if (ClientPockets.inRun || !ClientPockets.temp.isEmpty()) {
            rows.add(new Row(Section.TEMP, null));
            addRows(rows, cells(Section.TEMP, ClientPockets.temp), geo.cols());
        }
        return rows;
    }

    private static void addRows(List<Row> rows, List<Cell> cells, int cols) {
        for (int i = 0; i < cells.size(); i += cols) rows.add(new Row(null, cells.subList(i, Math.min(cells.size(), i + cols))));
        if (cells.isEmpty()) rows.add(new Row(null, List.of()));
    }

    private static List<Cell> cells(Section sec, List<ClientPockets.Entry> entries) {
        List<Integer> index = new ArrayList<>();
        List<Long> counts = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            if (!matches(entries.get(i).key())) continue;
            index.add(i);
            counts.add(entries.get(i).count());
        }
        List<Cell> cells = new ArrayList<>();
        for (StackList.SlotView v : StackList.slots(counts)) {
            ClientPockets.Entry e = entries.get(index.get(v.entry()));
            cells.add(new Cell(sec, index.get(v.entry()), e.key(), v.count(), e.count()));
        }
        return cells;
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post e) {
        search = null;
        if (!applies(e.getScreen())) return;
        AbstractContainerScreen<?> s = (AbstractContainerScreen<?>) e.getScreen();
        Geo g = geo(s);
        search = new EditBox(Minecraft.getInstance().font, g.x() + 4, g.y() + (g.inside() ? 1 : 4), g.w() - 8, 12,
                Component.translatable("deeppockets.search"));
        search.setHint(Component.translatable("deeppockets.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(query);
        search.setResponder(v -> {
            query = v;
            scroll = 0;
        });
        e.addListener(search);
    }

    /** The screen area of the hidden main inventory slots (x0, y0, x1, y1), or null if the screen has none. */
    private static int[] cover(AbstractContainerScreen<?> s) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        Inventory inv = Minecraft.getInstance().player.getInventory();
        for (Slot slot : s.getMenu().slots) {
            if (slot.container != inv || slot.getContainerSlot() < Storage.MAIN_FIRST || slot.getContainerSlot() > Storage.MAIN_LAST) continue;
            minX = Math.min(minX, slot.x);
            minY = Math.min(minY, slot.y);
            maxX = Math.max(maxX, slot.x);
            maxY = Math.max(maxY, slot.y);
        }
        if (minX == Integer.MAX_VALUE) return null;
        return new int[] {s.getGuiLeft() + minX - 1, s.getGuiTop() + minY - 1, s.getGuiLeft() + maxX + 17, s.getGuiTop() + maxY + 17};
    }

    /** Covers the hidden main inventory slots. */
    @SubscribeEvent
    public static void onBackground(ContainerScreenEvent.Render.Background e) {
        if (!applies(e.getContainerScreen())) return;
        AbstractContainerScreen<?> s = e.getContainerScreen();
        int[] c = cover(s);
        if (c == null) return;
        GuiGraphics g = e.getGuiGraphics();
        int x0 = c[0], y0 = c[1], x1 = c[2], y1 = c[3];
        g.fill(x0, y0, x1, y1, 0xFF18181E);
        g.renderOutline(x0, y0, x1 - x0, y1 - y0, EDGE);
        Geo geo = geo(s);
        if (geo.inside()) return;   // the panel itself is drawn here
        Font font = Minecraft.getInstance().font;
        String arrow = geo.left() ? "\u2190 " : "";
        String arrowR = geo.left() ? "" : " \u2192";
        Component label = Component.literal(arrow).append(Component.translatable("deeppockets.cover")).append(arrowR);
        g.drawString(font, label, (x0 + x1 - font.width(label)) / 2, (y0 + y1 - 8) / 2, MUTED, false);
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post e) {
        if (search == null || !applies(e.getScreen())) return;
        AbstractContainerScreen<?> s = (AbstractContainerScreen<?>) e.getScreen();
        GuiGraphics g = e.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        Geo geo = geo(s);
        search.setX(geo.x() + 4);
        search.setY(geo.y() + (geo.inside() ? 1 : 4));
        search.setWidth(geo.w() - 8);

        g.pose().pushPose();
        g.pose().translate(0, 0, 300);   // above the screen, below its dragged item
        g.fill(geo.x(), geo.y(), geo.x() + geo.w(), geo.y() + geo.h(), geo.inside() ? BG | 0xFF000000 : BG);   // inside: hides what it covers
        g.renderOutline(geo.x(), geo.y(), geo.w(), geo.h(), EDGE);
        search.render(g, e.getMouseX(), e.getMouseY(), e.getPartialTick());

        List<Row> rows = rows(geo);
        scroll = Math.max(0, Math.min(scroll, rows.size() - geo.rows()));
        Cell hovered = null;
        for (int r = 0; r < geo.rows() && r + scroll < rows.size(); r++) {
            Row row = rows.get(r + scroll);
            int y = geo.gridY() + r * 18;
            if (row.heading() != null) {
                boolean temp = row.heading() == Section.TEMP;
                List<ClientPockets.Entry> list = temp ? ClientPockets.temp : ClientPockets.safe;
                long total = list.stream().mapToLong(ClientPockets.Entry::count).sum();
                g.drawString(font, Component.translatable(temp ? "deeppockets.temp" : "deeppockets.safe")
                        .append(" (" + total + ")"), geo.gridX(), y + 5, temp ? TEMP_TEXT : SAFE_TEXT, false);
                continue;
            }
            for (int c = 0; c < row.cells().size(); c++) {
                Cell cell = row.cells().get(c);
                int x = geo.gridX() + c * 18;
                g.fill(x, y, x + 17, y + 17, cell.section() == Section.TEMP ? SLOT_TEMP : SLOT);
                g.renderItem(cell.key(), x, y);
                g.renderItemDecorations(font, cell.key(), x, y, "");   // durability bar, cooldown; the count is drawn below
                if (cell.count() > 1) count(g, font, cell.count(), x, y);
                if (in(e.getMouseX(), e.getMouseY(), x, y, 17, 17)) {
                    hovered = cell;
                    g.fill(x, y, x + 17, y + 17, HOVER);
                }
            }
        }
        if (rows.size() > geo.rows()) {   // scrollbar
            int trackX = geo.x() + geo.w() - (geo.inside() ? 4 : 5), trackY = geo.gridY(), trackH = geo.rows() * 18;
            int barH = Math.max(8, trackH * geo.rows() / rows.size());
            int barY = trackY + (trackH - barH) * scroll / Math.max(1, rows.size() - geo.rows());
            g.fill(trackX, trackY, trackX + 3, trackY + trackH, 0xFF202028);
            g.fill(trackX, barY, trackX + 3, barY + barH, 0xFF6A6A78);
        }
        g.pose().popPose();

        if (hovered != null && s.getMenu().getCarried().isEmpty()) {
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), hovered.key()));
            lines.add(Component.translatable("deeppockets.total", hovered.total()).withStyle(ChatFormatting.GRAY));
            if (hovered.section() == Section.TEMP)
                lines.add(Component.translatable(hovered.key().isDamageableItem() ? "deeppockets.temp_hint_tool" : "deeppockets.temp_hint").withStyle(ChatFormatting.RED));
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            g.renderTooltip(font, lines, Optional.empty(), hovered.key(), e.getMouseX(), e.getMouseY());
            g.pose().popPose();
        }
    }

    /** The count in the slot's corner; counts of 100 and more are drawn smaller so they stay inside the slot. */
    private static void count(GuiGraphics g, Font font, int n, int x, int y) {
        String t = String.valueOf(n);
        float scale = t.length() >= 3 ? 0.66f : 1f;
        g.pose().pushPose();
        g.pose().translate(x + 17, y + 17, 200);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, t, -font.width(t), -8, 0xFFFFFFFF, true);
        g.pose().popPose();
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static Cell cellAt(Geo geo, double mx, double my) {
        List<Row> rows = rows(geo);
        int r = (int) Math.floor((my - geo.gridY()) / 18), c = (int) Math.floor((mx - geo.gridX()) / 18);
        if (my < geo.gridY() || r >= geo.rows() || c < 0 || c >= geo.cols() || r + scroll >= rows.size()) return null;
        Row row = rows.get(r + scroll);
        return row.cells() == null || c >= row.cells().size() ? null : row.cells().get(c);
    }

    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre e) {
        if (search == null || !applies(e.getScreen())) return;
        AbstractContainerScreen<?> s = (AbstractContainerScreen<?>) e.getScreen();
        Geo geo = geo(s);
        double mx = e.getMouseX(), my = e.getMouseY();
        if (search.isMouseOver(mx, my)) {
            if (e.getButton() == 1) search.setValue("");   // right-click clears, like the creative search
            return;
        }
        if (search.isFocused()) {
            search.setFocused(false);
            if (s.getFocused() == search) s.setFocused(null);
        }
        boolean shift = Screen.hasShiftDown();
        if (in(mx, my, geo.x(), geo.y(), geo.w(), geo.h())) {
            e.setCanceled(true);
            skipRelease = true;
            ItemStack carried = s.getMenu().getCarried();
            if (!carried.isEmpty()) {
                send(Section.SAFE, -1, ItemStack.EMPTY, e.getButton() == 1 ? ClickPacket.Action.PUT_ONE : ClickPacket.Action.PUT_ALL);
                return;
            }
            Cell cell = cellAt(geo, mx, my);
            if (cell == null || !com.deeppockets.core.Routes.canTakeOut(cell.section())) return;   // temporary: locked
            ClickPacket.Action a = shift ? ClickPacket.Action.QUICK_MOVE
                    : e.getButton() == 1 ? ClickPacket.Action.TAKE_HALF : ClickPacket.Action.TAKE;
            send(cell.section(), cell.entry(), cell.key(), a);
            return;
        }
        // Shift-click on a chest's slot: straight into storage (the hidden slots it would go to aren't there).
        // Any click on a temporary item (dungeon loot): the same, as it can't be held.
        Slot slot = s.getSlotUnderMouse();
        boolean temporary = slot != null && com.deeppockets.Marks.isMarked(slot.getItem());
        if ((shift && e.getButton() == 0 || temporary) && slot != null && slot.hasItem()
                && slot.container != Minecraft.getInstance().player.getInventory()
                && !(slot instanceof ResultSlot) && !(slot.container instanceof ResultContainer)) {
            e.setCanceled(true);
            skipRelease = true;
            Net.CHANNEL.sendToServer(new StorePacket(s.getMenu().containerId, slot.index));
        }
    }

    private static void send(Section sec, int index, ItemStack key, ClickPacket.Action a) {
        Net.CHANNEL.sendToServer(new ClickPacket(sec, index, key, a));
    }

    @SubscribeEvent
    public static void onRelease(ScreenEvent.MouseButtonReleased.Pre e) {
        if (skipRelease) {
            skipRelease = false;
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre e) {
        if (search == null || !applies(e.getScreen())) return;
        Geo geo = geo((AbstractContainerScreen<?>) e.getScreen());
        if (!in(e.getMouseX(), e.getMouseY(), geo.x(), geo.y(), geo.w(), geo.h())) return;
        scroll -= (int) Math.signum(e.getScrollDelta());
        if (scroll < 0) scroll = 0;
        e.setCanceled(true);
    }

    /** While typing a search, keys go to the box (so E doesn't close the inventory). */
    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre e) {
        if (search == null || !search.isFocused() || e.getKeyCode() == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) return;
        search.keyPressed(e.getKeyCode(), e.getScanCode(), e.getModifiers());
        e.setCanceled(true);
    }
}
