package com.manadash.client;

import com.manadash.Config;
import com.manadash.ManaDash;
import com.manadash.Network;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** The mana bar and the Dash key. */
public final class ManaClient {
    public static final KeyMapping DASH_KEY = new KeyMapping("key.manadash.dash", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.manadash");

    private static float mana, max;

    private ManaClient() {}

    public static void set(float mana, float max) {
        ManaClient.mana = mana;
        ManaClient.max = max;
    }

    @Mod.EventBusSubscriber(modid = ManaDash.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(DASH_KEY);
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent event) {
            // Above the air bubbles, so it stacks on the right-hand side above the hunger bar.
            event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "mana_bar", (gui, g, partialTick, width, height) -> {
                Minecraft mc = Minecraft.getInstance();
                if (!Config.SHOW_BAR.get() || mc.options.hideGui || max <= 0 || !gui.shouldDrawSurvivalElements()) return;
                gui.setupOverlayRenderState(true, false);
                int right = width / 2 + 91, barWidth = 81;
                int top = height - gui.rightHeight - 1;
                int left = right - barWidth;
                g.fill(left - 1, top - 1, right + 1, top + 5, 0xFF000000);
                g.fill(left, top, right, top + 4, 0xFF1B2140);
                int filled = Math.round(barWidth * Math.min(1f, mana / max));
                if (filled > 0) {
                    g.fill(left, top, left + filled, top + 4, 0xFF3E7BFF);
                    g.fill(left, top, left + filled, top + 1, 0xFF8FB6FF); // highlight
                }
                if (Config.SHOW_NUMBERS.get()) {
                    String text = Math.round(mana) + "/" + Math.round(max);
                    g.drawString(mc.font, text, left - 2 - mc.font.width(text), top - 2, 0x8FB6FF, true);
                }
                gui.rightHeight += 7;
            });
        }
    }

    @Mod.EventBusSubscriber(modid = ManaDash.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class GameEvents {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer p = mc.player;
            while (DASH_KEY.consumeClick()) {
                if (p == null || mc.screen != null) continue;
                Network.CHANNEL.sendToServer(new Network.DashPacket(p.input.forwardImpulse, p.input.leftImpulse));
            }
        }

        @SubscribeEvent
        public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
            set(0, 0);
        }
    }
}
