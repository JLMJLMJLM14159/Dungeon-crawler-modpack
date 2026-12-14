package com.endlessgenerationmap.client;

import com.endlessgenerationmap.ClientConfig;
import com.endlessgeneration.EndlessGeneration;
import com.endlessgenerationmap.EndlessGenerationMap;
import com.endlessgenerationmap.MapSync;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** The client's copy of the map, the map key and the minimap. */
public final class ClientMap {
    public static final KeyMapping MAP_KEY = new KeyMapping("key.endlessgenerationmap.map", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.endlessgenerationmap");

    private static MapSync.MapPacket map = new MapSync.MapPacket(0, java.util.List.of(), java.util.List.of());

    private ClientMap() {}

    public static void set(MapSync.MapPacket packet) {
        map = packet;
    }

    public static MapSync.MapPacket get() {
        return map;
    }

    private static java.util.List<MapSync.Mate> mates = java.util.List.of();

    public static void setMates(MapSync.MatesPacket packet) {
        mates = packet.mates();
    }

    private static com.endlessgenerationmap.BossHint boss;

    public static void setBoss(MapSync.BossPacket packet) {
        boss = packet.hint();
    }

    /** Where the boss room is (wearing the seeker's circlet), or null. */
    public static com.endlessgenerationmap.BossHint boss() {
        return boss;
    }

    /** The other party members in the dungeon. */
    public static java.util.List<MapSync.Mate> mates() {
        return mates;
    }

    /** True when the player is in the dungeon and in a run. */
    public static boolean available() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.level().dimension() == EndlessGeneration.DUNGEON && !map.rooms().isEmpty();
    }

    /** The map entry of the room the player is standing in, or null. */
    public static MapSync.MapRoom currentRoom() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return null;
        int cx = Math.floorDiv(p.getBlockX(), 16), cz = Math.floorDiv(p.getBlockZ(), 16);
        for (MapSync.MapRoom r : map.rooms()) {
            if (cx >= r.minCellX() && cx < r.minCellX() + r.cellsX() && cz >= r.minCellZ() && cz < r.minCellZ() + r.cellsZ()) return r;
        }
        return null;
    }

    /** Deepest depth among the rooms the player has been in. */
    public static int deepest() {
        return map.rooms().stream().filter(MapSync.MapRoom::visited).mapToInt(MapSync.MapRoom::depth).max().orElse(0);
    }

    @Mod.EventBusSubscriber(modid = EndlessGenerationMap.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(MAP_KEY);
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("dungeon_minimap", (gui, g, partialTick, screenWidth, screenHeight) -> {
                Minecraft mc = Minecraft.getInstance();
                if (!ClientConfig.SHOW_MINIMAP.get() || mc.options.hideGui || mc.options.renderDebug || mc.screen instanceof DungeonMapScreen || !available()) return;
                LocalPlayer p = mc.player;
                int size = ClientConfig.MINIMAP_SIZE.get();
                ClientConfig.Corner corner = ClientConfig.MINIMAP_CORNER.get();
                boolean right = corner == ClientConfig.Corner.TOP_RIGHT || corner == ClientConfig.Corner.BOTTOM_RIGHT;
                boolean bottom = corner == ClientConfig.Corner.BOTTOM_LEFT || corner == ClientConfig.Corner.BOTTOM_RIGHT;
                int textHeight = mc.font.lineHeight + 3;
                int dx = 4 + ClientConfig.MINIMAP_OFFSET_X.get(), dy = 4 + ClientConfig.MINIMAP_OFFSET_Y.get();
                int left = right ? screenWidth - dx - size : dx;
                int top = bottom ? screenHeight - dy - size - textHeight : dy;
                if (corner == ClientConfig.Corner.TOP_RIGHT) top += effectRows(p) * 26;
                double x = p.getX(), z = p.getZ();
                g.fill(left - 1, top - 1, left + size + 1, top + size + 1, 0xFF000000);
                MapRenderer.draw(g, map, left, top, size, size, x / 16, z / 16, 8, x, z, p.getYRot(), mates, boss, true);
                MapSync.MapRoom room = currentRoom();
                if (room != null) {
                    Component text = Component.translatable("endlessgenerationmap.map.depth", map.floor(), room.depth());
                    int tx = right ? left + size - mc.font.width(text) : left;
                    g.drawString(mc.font, text, tx, top + size + 3, 0xFFFFFF, true);
                }
            });
        }
    }

    /** Rows of potion effect icons vanilla draws in the top right: good effects in the first, bad ones always in the second. */
    private static int effectRows(LocalPlayer p) {
        boolean good = false, bad = false;
        for (net.minecraft.world.effect.MobEffectInstance e : p.getActiveEffects()) {
            if (!e.showIcon()) continue;
            if (e.getEffect().isBeneficial()) good = true;
            else bad = true;
        }
        return bad ? 2 : good ? 1 : 0;
    }

    @Mod.EventBusSubscriber(modid = EndlessGenerationMap.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class GameEvents {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            while (MAP_KEY.consumeClick()) {
                if (mc.screen != null || mc.player == null) continue;
                if (available()) mc.setScreen(new DungeonMapScreen());
                else mc.player.displayClientMessage(Component.translatable("endlessgenerationmap.map.unavailable"), true);
            }
        }

        @SubscribeEvent
        public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
            set(new MapSync.MapPacket(0, java.util.List.of(), java.util.List.of()));
            mates = java.util.List.of();
            boss = null;
        }
    }
}
