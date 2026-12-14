package com.baseshop.client;

import com.baseshop.core.Money;
import com.baseshop.net.BuyPacket;
import com.baseshop.net.SellPacket;
import com.baseshop.net.ShopNet;
import com.baseshop.net.ShopStatePacket;
import com.baseshop.net.UndoPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The shop: Buy, Sell and Recent sales tabs, with the balance at the top. */
public final class ShopScreen extends Screen {
    private static final int W = 236, H = 216, COLS = 12, ROWS = 7, CELL = 18, SALE_ROWS = 7;
    private enum Tab { BUY, SELL, SALES }

    private ShopStatePacket state;
    private Tab tab = Tab.BUY;
    private int scroll;
    private EditBox search;
    private Component message;
    private final List<ItemStack> buyStacks = new ArrayList<>();
    private final List<ShopStatePacket.BuyEntry> buyShown = new ArrayList<>();
    private final List<ShopStatePacket.SellEntry> sellShown = new ArrayList<>();

    private ShopScreen(ShopStatePacket state) {
        super(Component.translatable("baseshop.title"));
        this.state = state;
    }

    /** A state message from the server: opens the screen, or refreshes it if it's open. */
    public static void receive(ShopStatePacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ShopScreen s) s.update(msg);
        else if (msg.open()) mc.setScreen(new ShopScreen(msg));
    }

    private void update(ShopStatePacket msg) {
        this.state = msg;
        if (msg.message() != null) this.message = msg.message();
        filter();
        scroll = Math.min(scroll, maxScroll());
        rebuild();
    }

    private int left() { return (width - W) / 2; }

    private int top() { return (height - H) / 2; }

    @Override
    protected void init() {
        String text = search == null ? "" : search.getValue();
        search = new EditBox(font, left() + 8, top() + 40, W - 16, 14, Component.translatable("baseshop.search"));
        search.setValue(text);
        search.setResponder(s -> { scroll = 0; filter(); });
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        int x = left() + 8, y = top() + 18;
        addRenderableWidget(tabButton(Tab.BUY, "baseshop.tab.buy", x));
        addRenderableWidget(tabButton(Tab.SELL, "baseshop.tab.sell", x + 74));
        addRenderableWidget(tabButton(Tab.SALES, "baseshop.tab.sales", x + 148));
        if (tab != Tab.SALES) addRenderableWidget(search);
        if (tab == Tab.SALES) {
            List<ShopStatePacket.SaleEntry> sales = state.sales();
            for (int i = 0; i < SALE_ROWS && scroll + i < sales.size(); i++) {
                ShopStatePacket.SaleEntry s = sales.get(scroll + i);
                addRenderableWidget(Button.builder(Component.translatable("baseshop.undo"),
                                b -> ShopNet.CHANNEL.sendToServer(new UndoPacket(s.id())))
                        .bounds(left() + W - 58, rowY(i), 50, 18).build());
            }
        }
        filter();
    }

    private Button tabButton(Tab t, String key, int x) {
        Button b = Button.builder(Component.translatable(key), btn -> { tab = t; scroll = 0; rebuild(); })
                .bounds(x, top() + 18, 72, 18).build();
        b.active = tab != t;
        return b;
    }

    private void filter() {
        buyShown.clear();
        buyStacks.clear();
        String q = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        List<ShopStatePacket.BuyEntry> all = new ArrayList<>(state.buy());
        all.sort(Comparator.comparing(e -> name(e.item())));
        for (ShopStatePacket.BuyEntry e : all) {
            ItemStack s = stack(e.item());
            if (s.isEmpty()) continue;
            if (!q.isEmpty() && !s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) continue;
            buyShown.add(e);
            buyStacks.add(s);
        }
        sellShown.clear();
        for (ShopStatePacket.SellEntry e : state.sell())
            if (q.isEmpty() || e.stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) sellShown.add(e);
    }

    private static ItemStack stack(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Item item = rl == null ? Items.AIR : BuiltInRegistries.ITEM.get(rl);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static String name(String id) {
        return stack(id).getHoverName().getString();
    }

    private int gridTop() { return top() + 58; }

    private int rowY(int i) { return top() + 42 + i * 20; }

    private int size() {
        return switch (tab) {
            case BUY -> buyStacks.size();
            case SELL -> sellShown.size();
            case SALES -> state.sales().size();
        };
    }

    private int maxScroll() {
        if (tab == Tab.SALES) return Math.max(0, size() - SALE_ROWS);
        int rows = (size() + COLS - 1) / COLS;
        return Math.max(0, rows - ROWS);
    }

    /** Index into the current grid under the mouse, or -1. */
    private int cellAt(double mx, double my) {
        if (tab == Tab.SALES) return -1;
        int gx = (int) Math.floor((mx - left() - 10) / CELL), gy = (int) Math.floor((my - gridTop()) / CELL);
        if (gx < 0 || gx >= COLS || gy < 0 || gy >= ROWS) return -1;
        int i = (scroll + gy) * COLS + gx;
        return i < size() ? i : -1;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int l = left(), t = top();
        g.fill(l, t, l + W, t + H, 0xF0201A14);
        g.renderOutline(l, t, W, H, 0xFF8B6B3E);
        g.drawString(font, title, l + 8, t + 6, 0xFFE8C77A, false);
        Component bal = Component.translatable("baseshop.balance", Money.format(state.balance()));
        g.drawString(font, bal, l + W - 8 - font.width(bal), t + 6, 0xFFFFFFFF, false);
        super.render(g, mx, my, pt);

        if (tab == Tab.SALES) renderSales(g);
        else renderGrid(g);

        if (message != null) {
            var lines = font.split(message, W - 16);
            for (int i = 0; i < lines.size() && i < 2; i++)
                g.drawCenteredString(font, lines.get(i), l + W / 2, t + H - (lines.size() > 1 ? 24 : 14) + i * 10, 0xFFFFE080);
        }
        if (size() == 0) g.drawCenteredString(font, Component.translatable("baseshop.empty." + tab.name().toLowerCase(Locale.ROOT)),
                l + W / 2, t + 100, 0xFFAAAAAA);

        int i = cellAt(mx, my);
        if (i >= 0) g.renderComponentTooltip(font, tooltip(i), mx, my);
    }

    private void renderGrid(GuiGraphics g) {
        int x0 = left() + 10, y0 = gridTop();
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) {
                int i = (scroll + r) * COLS + c;
                int x = x0 + c * CELL, y = y0 + r * CELL;
                g.fill(x, y, x + 16, y + 16, 0x40FFFFFF);
                if (i >= size()) continue;
                if (tab == Tab.BUY) {
                    g.renderItem(buyStacks.get(i), x, y);
                } else {
                    ShopStatePacket.SellEntry e = sellShown.get(i);
                    if (e.source() == SellPacket.SAFE) g.renderOutline(x - 1, y - 1, 18, 18, 0xFF55C060);
                    if (e.centsEach() <= 0) g.fill(x, y, x + 16, y + 16, 0x60000000);
                    g.renderItem(e.stack(), x, y);
                    g.renderItemDecorations(font, e.stack(), x, y, e.count() > 1 ? shortCount(e.count()) : null);
                }
            }
    }

    private static String shortCount(int n) {
        if (n >= 10_000) return (n / 1000) + "k";
        if (n >= 1000) return (n / 1000) + "." + (n % 1000 / 100) + "k";
        return String.valueOf(n);
    }

    private void renderSales(GuiGraphics g) {
        List<ShopStatePacket.SaleEntry> sales = state.sales();
        for (int i = 0; i < SALE_ROWS && scroll + i < sales.size(); i++) {
            ShopStatePacket.SaleEntry s = sales.get(scroll + i);
            int y = rowY(i);
            g.renderItem(s.stack(), left() + 10, y + 1);
            g.renderItemDecorations(font, s.stack(), left() + 10, y + 1);
            String name = font.plainSubstrByWidth(s.stack().getHoverName().getString(), 110);
            g.drawString(font, name, left() + 30, y + 5, 0xFFFFFFFF, false);
            String money = "+" + Money.format(s.cents());
            g.drawString(font, money, left() + W - 64 - font.width(money), y + 5, 0xFF80E080, false);
        }
    }

    private List<Component> tooltip(int i) {
        List<Component> lines = new ArrayList<>();
        if (tab == Tab.BUY) {
            ShopStatePacket.BuyEntry e = buyShown.get(i);
            ItemStack s = buyStacks.get(i);
            lines.add(s.getHoverName());
            lines.add(Component.translatable("baseshop.tip.buy", Money.format(e.cents())).withStyle(ChatFormatting.GOLD));
            int n = s.getMaxStackSize();
            if (n > 1) lines.add(Component.translatable("baseshop.tip.buy_stack", n, Money.format(e.cents() * n)).withStyle(ChatFormatting.GRAY));
            return lines;
        }
        ShopStatePacket.SellEntry e = sellShown.get(i);
        lines.addAll(Screen.getTooltipFromItem(Minecraft.getInstance(), e.stack()));
        if (e.source() == SellPacket.SAFE) lines.add(Component.translatable("baseshop.tip.in_safe").withStyle(ChatFormatting.GREEN));
        if (e.centsEach() == ShopStatePacket.FULL) lines.add(Component.translatable("baseshop.not_empty").withStyle(ChatFormatting.RED));
        else if (e.centsEach() < 0) lines.add(Component.translatable("baseshop.no_price").withStyle(ChatFormatting.RED));
        else if (e.centsEach() == 0) lines.add(Component.translatable("baseshop.worthless").withStyle(ChatFormatting.RED));
        else {
            lines.add(Component.translatable("baseshop.tip.sell", Money.format(e.centsEach())).withStyle(ChatFormatting.GOLD));
            int n = e.source() == SellPacket.SAFE ? Math.min(e.count(), e.stack().getMaxStackSize()) : e.count();
            if (n > 1) lines.add(Component.translatable("baseshop.tip.sell_stack", n, Money.format(e.centsEach() * n)).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = cellAt(mx, my);
        if (i >= 0 && button == 0) {
            boolean shift = hasShiftDown();
            if (tab == Tab.BUY) ShopNet.CHANNEL.sendToServer(new BuyPacket(buyShown.get(i).item(), shift));
            else {
                ShopStatePacket.SellEntry e = sellShown.get(i);
                ShopNet.CHANNEL.sendToServer(new SellPacket(e.source(), e.slot(), e.stack(), shift));
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int before = scroll;
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(delta)));
        if (scroll != before && tab == Tab.SALES) rebuild();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
